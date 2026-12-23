package at.grundwasser.measurements;

import at.grundwasser.well.S3WellStore;
import at.grundwasser.well.WellCalculator;
import at.grundwasser.well.WellException;
import at.grundwasser.well.WellMeasure;
import at.grundwasser.well.WellProfile;
import at.grundwasser.well.WellStore;
import at.grundwasser.well.WellTimeline;

import java.io.IOException;
import java.io.PrintStream;
import java.util.function.Supplier;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.*;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Local, private light-probe observations and their append-only daily revisions. */
public final class ManualMeasurements {
    static final ZoneId ZONE = ZoneId.of("Europe/Vienna");
    public static final String HEADER = "datum;uhrzeit;abstich_m";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT);
    private ManualMeasurements() {}
    public static void main(String[] args) {
        System.exit(run(args, System.getenv(), System.out, System.err, () -> {
            var s3 = software.amazon.awssdk.services.s3.S3Client.builder()
                    .httpClientBuilder(software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient.builder()).build();
            return new S3ManualMeasurementStore(s3, System.getenv("MANUAL_BUCKET"));
        }, Clock.systemUTC(), () -> {
            String bucket = System.getenv("WELL_BUCKET");
            if (bucket == null || bucket.isBlank()) return Optional.empty();
            var s3 = software.amazon.awssdk.services.s3.S3Client.builder()
                    .httpClientBuilder(software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient.builder()).build();
            try (s3) { return profileSource(new S3WellStore(s3, bucket)).current(); }
        }));
    }

    static int run(String[] args, Map<String, String> env, PrintStream out, PrintStream err,
                   Supplier<Store> storeSupplier, Clock clock) {
        return run(args, env, out, err, storeSupplier, clock, Optional::empty);
    }

    public static int run(String[] args, Map<String, String> env, PrintStream out, PrintStream err,
                   Supplier<Store> storeSupplier, Clock clock, ProfileSource profiles) {
        try {
            if (args.length == 2 && Set.of("history", "query").contains(args[0])) {
                var stored = storeSupplier.get().read().orElseThrow(() -> new WellException("SERIES_MISSING"));
                String body;
                if (args[0].equals("history")) body = json(stored.series());
                else {
                    var results = query(stored.series(), profiles);
                    var mapper = new ObjectMapper();
                    var array = mapper.createArrayNode();
                    for (var result : results) {
                        var node = array.addObject();
                        node.put("date", result.date().toString());
                        node.put("depthMetres", result.measurement().depthMetres());
                        node.put("measuringPointId", result.measuringPointId());
                        node.put("profileRevision", result.profileRevision());
                        node.put("status", result.status());
                        node.set("waterColumnCm", mapper.valueToTree(result.waterColumnCm()));
                        node.set("warnings", mapper.valueToTree(result.warnings()));
                    }
                    body = mapper.writeValueAsString(array);
                }
                writePrivate(Path.of(args[1]), body);
                out.println("export complete");
                return 0;
            }
            if (args.length != 2 || !Set.of("validate", "import").contains(args[0])) {
                throw new WellException("INVALID_ARGUMENTS");
            }
            CsvResult result = parse(Path.of(args[1]));
            List<CsvError> errors = new ArrayList<>(result.errors());
            List<Revision> revisions = new ArrayList<>();
            for (Input input : result.rows()) {
                try { revisions.add(revision(input, clock)); }
                catch (WellException e) { errors.add(new CsvError(input.line(), e.code())); }
            }
            if (!errors.isEmpty()) {
                errors.forEach(e -> err.println("line=" + e.line() + " code=" + e.code()));
                return 2;
            }
            if (args[0].equals("validate")) {
                out.println("valid rows=" + revisions.size());
                return 0;
            }
            String wellId = env.get("MANUAL_WELL_ID");
            if (wellId == null || wellId.isBlank()) throw new WellException("MISSING_WELL_ID");
            importRevisions(storeSupplier.get(), wellId, revisions, out);
            return 0;
        } catch (WellException e) {
            err.println(e.code());
        } catch (IOException e) {
            err.println("CSV_READ_FAILED");
        } catch (RuntimeException e) {
            err.println("CLI_FAILED");
        }
        return 1;
    }

    private static void writePrivate(Path path, String content) throws IOException {
        Path target = path.toAbsolutePath().normalize();
        Path directory = target.getParent().toRealPath();
        for (Path parent = directory; parent != null; parent = parent.getParent()) {
            if (Files.exists(parent.resolve(".git"))) throw new WellException("PRIVATE_PATH_IN_REPO");
        }
        Path created = Files.createFile(directory.resolve(target.getFileName()),
                java.nio.file.attribute.PosixFilePermissions.asFileAttribute(java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")));
        Files.writeString(created, content, StandardCharsets.UTF_8);
    }

    record Input(int line, String dateText, String timeText, String depthText, LocalDate date, LocalTime time, BigDecimal depth) {}
    public record Revision(String dateText, String timeText, String depthText, BigDecimal depthMetres, LocalDate date,
                    LocalTime time, ZoneOffset offset, Instant measuredAt, Instant capturedAt,
                    String method, String unit, String source) {
        public Revision { depthMetres = depthMetres.stripTrailingZeros(); }
    }
    public record Day(LocalDate date, List<Revision> revisions) {
        public Day { revisions = List.copyOf(revisions); if (revisions.isEmpty()) throw new IllegalArgumentException("EMPTY_REVISIONS"); }
        Revision current() { return revisions.get(revisions.size()-1); }
    }
    public record Series(String wellId, List<Day> days) {
        public Series { days = days.stream().sorted(Comparator.comparing(Day::date)).toList(); }
    }
    record CsvError(int line, String code) {}
    record CsvResult(List<Input> rows, List<CsvError> errors) { boolean valid() { return errors.isEmpty(); } }

    public interface Store { Optional<Stored> read(); void create(Series series); void replace(Series series, String expectedETag); }
    public record Stored(Series series, String eTag) {}

    static Series merge(Series existing, String wellId, List<Revision> incoming) {
        if (existing != null && !existing.wellId().equals(wellId)) throw new WellException("WELL_ID_MISMATCH");
        Map<LocalDate,Day> days=new TreeMap<>(); if(existing!=null) existing.days().forEach(d->days.put(d.date(),d));
        for(Revision r:incoming) {
            Day prior=days.get(r.date());
            if(prior==null) days.put(r.date(),new Day(r.date(),List.of(r)));
            else { Revision current=prior.current();
                if(current.time().equals(r.time()) && current.depthMetres().compareTo(r.depthMetres())==0) continue;
                List<Revision> all=new ArrayList<>(prior.revisions()); all.add(r); days.put(r.date(),new Day(r.date(),all)); }
        }
        return new Series(wellId,List.copyOf(days.values()));
    }

    static String json(Series s) {
        StringBuilder b=new StringBuilder("{\"wellId\":").append(quote(s.wellId())).append(",\"days\":[");
        for(int i=0;i<s.days().size();i++){if(i>0)b.append(',');Day d=s.days().get(i);b.append("{\"date\":").append(quote(d.date().toString())).append(",\"revisions\":[");
            for(int j=0;j<d.revisions().size();j++){if(j>0)b.append(',');Revision r=d.revisions().get(j);b.append("{\"dateText\":").append(quote(r.dateText())).append(",\"timeText\":").append(quote(r.timeText())).append(",\"depthText\":").append(quote(r.depthText())).append(",\"depthMetres\":").append(r.depthMetres().toPlainString()).append(",\"date\":").append(quote(r.date().toString())).append(",\"time\":").append(quote(r.time().toString())).append(",\"offset\":").append(quote(r.offset().toString())).append(",\"measuredAt\":").append(quote(r.measuredAt().toString())).append(",\"capturedAt\":").append(quote(r.capturedAt().toString())).append(",\"method\":").append(quote(r.method())).append(",\"unit\":").append(quote(r.unit())).append(",\"source\":").append(quote(r.source())).append('}');} b.append("]}");}
        return b.append("]}").toString();
    }
    private static String quote(String s) { return com.fasterxml.jackson.databind.node.TextNode.valueOf(s).toString(); }
    public static Series parseJson(String json) {
        try {
            JsonNode root=new ObjectMapper().enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).readTree(json);
            if (!root.isObject() || !root.path("wellId").isTextual() || root.path("wellId").asText().isBlank() || !root.path("days").isArray()) {
                throw new WellException("INVALID_MANUAL_SERIES_JSON");
            }
            String id=root.path("wellId").asText(); List<Day> days=new ArrayList<>();
            for(JsonNode d:root.path("days")){LocalDate date=LocalDate.parse(d.path("date").asText());List<Revision> revisions=new ArrayList<>();
                for(JsonNode r:d.path("revisions")){LocalDate rd=LocalDate.parse(r.path("date").asText());LocalTime time=LocalTime.parse(r.path("time").asText());
                    if (!rd.equals(date) || !r.path("depthMetres").isNumber() || !r.path("depthText").isTextual()) throw new WellException("INVALID_MANUAL_SERIES_JSON");
                    revisions.add(new Revision(r.path("dateText").asText(),r.path("timeText").asText(),r.path("depthText").asText(),r.path("depthMetres").decimalValue(),rd,time,ZoneOffset.of(r.path("offset").asText()),Instant.parse(r.path("measuredAt").asText()),Instant.parse(r.path("capturedAt").asText()),r.path("method").asText(),r.path("unit").asText(),r.path("source").asText()));}
                days.add(new Day(date,revisions));}
            if (days.stream().map(Day::date).distinct().count() != days.size()) throw new WellException("INVALID_MANUAL_SERIES_JSON");
            return new Series(id,days);
        } catch(Exception e){throw new WellException("INVALID_MANUAL_SERIES_JSON");}
    }

    static CsvResult parse(Path path) throws IOException { return parse(Files.readString(path, StandardCharsets.UTF_8)); }
    static CsvResult parse(String csv) {
        String[] lines = csv.replace("\r\n", "\n").split("\n", -1);
        List<CsvError> errors = new ArrayList<>(); List<Input> rows = new ArrayList<>();
        if (lines.length < 2 || (lines.length == 2 && lines[1].isEmpty())) return new CsvResult(List.of(), List.of(new CsvError(1,"EMPTY_FILE")));
        if (!HEADER.equals(lines[0])) errors.add(new CsvError(1,"INVALID_HEADER"));
        Map<LocalDate,Integer> dates = new HashMap<>();
        for (int i=1;i<lines.length;i++) {
            if (lines[i].isEmpty() && i==lines.length-1) continue;
            String[] f=lines[i].split(";",-1); if(f.length!=3){errors.add(new CsvError(i+1,"INVALID_COLUMN_COUNT"));continue;}
            try {
                LocalDate d;
                try { d = LocalDate.parse(f[0], DATE); }
                catch (DateTimeException e) { throw new IllegalArgumentException("INVALID_DATE"); }
                LocalTime t = LocalTime.parse(f[1], TIME);
                if (!f[2].matches("(?:0|[1-9][0-9]*)(?:,[0-9]+)?")) throw new IllegalArgumentException("INVALID_DEPTH");
                BigDecimal depth=new BigDecimal(f[2].replace(',','.')); Input row=new Input(i+1,f[0],f[1],f[2],d,t,depth); rows.add(row);
                Integer previous=dates.putIfAbsent(d,i+1); if(previous!=null){errors.add(new CsvError(previous,"DUPLICATE_DAY"));errors.add(new CsvError(i+1,"DUPLICATE_DAY"));}
            } catch(DateTimeException e) { errors.add(new CsvError(i+1, "INVALID_TIME")); }
            catch(IllegalArgumentException e){errors.add(new CsvError(i+1,e.getMessage()));}
        }
        return new CsvResult(List.copyOf(rows),List.copyOf(errors));
    }

    static Revision revision(Input input, Clock clock) {
        return revision(input, clock, "private-csv");
    }

    static Revision revision(Input input, Clock clock, String source) {
        List<ZoneOffset> offsets=ZONE.getRules().getValidOffsets(LocalDateTime.of(input.date(),input.time()));
        if(offsets.isEmpty()) throw new WellException("NONEXISTENT_LOCAL_TIME");
        if(offsets.size()>1) throw new WellException("AMBIGUOUS_LOCAL_TIME");
        ZoneOffset offset=offsets.get(0);
        return new Revision(input.dateText(),input.timeText(),input.depthText(),input.depth(),input.date(),input.time(),offset,
                LocalDateTime.of(input.date(),input.time()).toInstant(offset),clock.instant(),"LIGHT_PROBE","m",source);
    }

    static int validateFile(Path path) throws IOException {
        CsvResult result=parse(path);
        if(!result.valid()){result.errors().forEach(e->System.err.println("line="+e.line()+" code="+e.code()));return 2;}
        for(Input row:result.rows()) try { revision(row,Clock.systemUTC()); }
        catch(WellException e){System.err.println("line="+row.line()+" code="+e.code());return 2;}
        System.out.println("valid rows="+result.rows().size()); return 0;
    }
    static void importRows(Store store,String wellId,Path csv,Clock clock) throws IOException {
        CsvResult checked=parse(csv); if(!checked.valid())throw new WellException("INVALID_CSV");
        List<Revision> revisions=new ArrayList<>(); for(Input i:checked.rows()) revisions.add(revision(i,clock));
        importRevisions(store, wellId, revisions, System.out);
    }

    private static void importRevisions(Store store, String wellId, List<Revision> revisions, PrintStream out) {
        Optional<Stored> before = store.read();
        Series existing = before.map(Stored::series).orElse(null);
        Series merged = merge(existing, wellId, revisions);
        Map<LocalDate, Day> previousDays = new HashMap<>();
        if (existing != null) existing.days().forEach(day -> previousDays.put(day.date(), day));
        long added = merged.days().size() - previousDays.size();
        long corrected = merged.days().stream().filter(day -> previousDays.containsKey(day.date())
                && !previousDays.get(day.date()).equals(day)).count();
        out.println("new days=" + added + " corrected days=" + corrected);
        if (added == 0 && corrected == 0) return;
        if (before.isEmpty()) store.create(merged);
        else store.replace(merged, before.get().eTag());
    }

    public record ProfileRevision(String id, WellProfile profile) {}
    public interface ProfileSource { Optional<ProfileRevision> current(); }
    record QueryResult(LocalDate date, Revision measurement, String measuringPointId, String profileRevision,
                       WellMeasure waterColumnCm, String status, List<String> warnings) {}

    public static ProfileSource profileSource(WellStore store) {
        return () -> store.readCurrent().map(stored -> new ProfileRevision(
                stored.revision().revisionId(), stored.revision().profile()));
    }

    static List<QueryResult> query(Store store, ProfileSource profiles) {
        return store.read().map(stored -> query(stored.series(), profiles)).orElse(List.of());
    }

    static List<QueryResult> query(Series series, ProfileSource profiles) {
        Optional<ProfileRevision> found = profiles.current();
        if (found.isEmpty()) return series.days().stream().map(d -> unknown(d, null, "PROFILE_MISSING")).toList();
        var revision = found.get();
        WellProfile profile = revision.profile();
        if (!series.wellId().equals(profile.wellId())) throw new WellException("WELL_ID_MISMATCH");
        WellTimeline timeline = new WellTimeline(profile);
        return series.days().stream().map(day -> {
            Revision measurement = day.current();
            var state = timeline.select(day.date()).state();
            if (state == null) return unknown(day, revision.id(), "PROFILE_STATE_MISSING");
            var calculation = WellCalculator.calculate(state, measurement.depthMetres());
            return new QueryResult(day.date(), measurement, state.measuringPointId(), revision.id(),
                    calculation.waterColumnCm(), calculation.hasContradiction() ? calculation.contradictionCode() : "OK",
                    calculation.warnings());
        }).toList();
    }

    private static QueryResult unknown(Day day, String profileRevision, String status) {
        return new QueryResult(day.date(), day.current(), null, profileRevision, WellMeasure.unknown(), status, List.of());
    }
}
