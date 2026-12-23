package at.grundwasser.well;

import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.function.Supplier;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Local CLI for validating private well profiles, computing well water metrics,
 * and importing versioned profiles into private S3.
 */
public final class WellCli {
    public static void main(String[] args) {
        int status = run(args, System.getenv(), System.out, System.err);
        if (status != 0) System.exit(status);
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        return run(args, System.getenv(), out, err);
    }

    static int run(String[] args, Map<String, String> env, PrintStream out, PrintStream err) {
        return run(args, out, err, () -> createS3Store(env), Clock.systemUTC());
    }

    static int run(
            String[] args,
            PrintStream out,
            PrintStream err,
            Supplier<WellStore> storeSupplier,
            Clock clock
    ) {
        try {
            if (args == null || args.length < 1) throw new WellException("INVALID_ARGUMENTS");
            String command = args[0];

            switch (command) {
                case "validate" -> {
                    if (args.length < 2) throw new WellException("INVALID_ARGUMENTS");
                    Path profilePath = resolvePrivateFile(args[1]);
                    WellProfile raw = WellJson.parseProfile(profilePath);
                    WellValidator.Result validation = WellValidator.validate(raw);
                    out.println("VALID");
                    out.println("states=" + validation.profile().states().size());
                    for (String w : validation.warnings()) {
                        out.println("WARNING=" + w);
                    }
                    return 0;
                }
                case "calc" -> {
                    if (args.length < 5) throw new WellException("INVALID_ARGUMENTS");
                    Path profilePath = resolvePrivateFile(args[1]);
                    WellProfile raw = WellJson.parseProfile(profilePath);
                    WellValidator.Result validation = WellValidator.validate(raw);
                    LocalDate date = parseDate(args[2]);
                    String measuringPointId = args[3];
                    BigDecimal readingMeters = parseDecimal(args[4]);
                    var timeline = new WellTimeline(validation.profile());
                    var selection = timeline.select(date, measuringPointId);
                    if (!selection.isFound()) {
                        err.println(selection.reasonCode());
                        return 1;
                    }
                    var state = selection.state();
                    var calc = WellCalculator.calculate(state, readingMeters);
                    if (calc.hasContradiction()) {
                        err.println(calc.contradictionCode());
                        return 1;
                    }
                    printCalculation(out, state, calc, validation.warnings());
                    return 0;
                }
                case "import" -> {
                    if (args.length < 2) throw new WellException("INVALID_ARGUMENTS");
                    Path profilePath = resolvePrivateFile(args[1]);
                    WellProfile raw = WellJson.parseProfile(profilePath);
                    WellValidator.validate(raw);
                    WellStore store = storeSupplier.get();
                    var result = WellImporter.importProfile(store, raw, clock, preview -> {
                        out.println("PREVIEW:" + preview.kind());
                        for (var p : preview.periods()) {
                            out.println("  " + p.changeType() + " " + p.validFrom() + " (" + p.reason() + ")");
                        }
                    });
                    out.println("IMPORT:" + result.kind() + " version=" + result.versionId());
                    return 0;
                }
                case "versions" -> {
                    WellStore store = storeSupplier.get();
                    for (var v : store.listVersions()) {
                        out.println(v.versionId() + " " + v.lastModified() + " latest=" + v.latest());
                    }
                    return 0;
                }
                case "get-version" -> {
                    if (args.length < 2) throw new WellException("INVALID_ARGUMENTS");
                    WellStore store = storeSupplier.get();
                    var stored = store.readVersion(args[1]);
                    if (stored.isEmpty()) {
                        err.println("VERSION_NOT_FOUND");
                        return 1;
                    }
                    out.println(WellJson.writeRevision(stored.get().revision()));
                    return 0;
                }
                default -> throw new WellException("UNKNOWN_COMMAND");
            }
        } catch (WellException e) {
            err.println(e.getMessage());
            return 1;
        } catch (IOException e) {
            err.println("PROFILE_READ_FAILED");
            return 1;
        } catch (software.amazon.awssdk.core.exception.SdkException e) {
            err.println("AWS_ACCESS_FAILED");
            return 1;
        } catch (RuntimeException e) {
            err.println("CLI_FAILED");
            return 1;
        }
    }

    private static WellStore createS3Store(Map<String, String> env) {
        String bucket = env.get("WELL_BUCKET");
        String key = env.getOrDefault("WELL_KEY", S3WellStore.DEFAULT_KEY);
        var http = UrlConnectionHttpClient.create();
        var s3 = S3Client.builder().httpClient(http).build();
        return new S3WellStore(s3, bucket, key);
    }

    static Path resolvePrivateFile(String rawPath) throws IOException {
        if (rawPath == null || rawPath.isBlank()) throw new WellException("MISSING_PROFILE_PATH");
        Path path = Path.of(rawPath).toAbsolutePath().normalize();
        if (!Files.isRegularFile(path)) throw new WellException("PROFILE_NOT_FOUND");
        Path real = path.toRealPath();
        for (Path parent = real.getParent(); parent != null; parent = parent.getParent()) {
            if (Files.exists(parent.resolve(".git"))) throw new WellException("PRIVATE_PATH_IN_REPO");
        }
        return real;
    }

    private static LocalDate parseDate(String raw) {
        try {
            return LocalDate.parse(raw.strip());
        } catch (DateTimeParseException | NullPointerException e) {
            throw new WellException("INVALID_DATE", "messdatum");
        }
    }

    private static BigDecimal parseDecimal(String raw) {
        try {
            return new BigDecimal(raw.strip().replace(',', '.'));
        } catch (NumberFormatException | NullPointerException e) {
            throw new WellException("INVALID_NUMBER", "abstich");
        }
    }

    private static void printCalculation(PrintStream out, WellProfile.WellState state,
                                         WellCalculator.Calculation calc, java.util.List<String> warnings) {
        out.println("Zustand ab: " + state.validFrom() + " (" + state.reason() + ")");
        out.println("Bauart: " + state.constructionType());
        out.println("Messpunkt: " + state.measuringPointId() + " - " + state.measuringPointDescription());
        out.println("Wassersäule: " + formatRounded(calc.waterColumnCm(), "cm"));
        out.println("Pumpenüberdeckung: " + formatRounded(calc.pumpCoverCm(), "cm"));
        out.println("Ansaugüberdeckung: " + formatRounded(calc.suctionCoverCm(), "cm"));
        out.println("Volumen: " + formatRounded(calc.volumeLiters(), "Liter"));
        for (String w : warnings) out.println("Hinweis: " + w);
        for (String w : calc.warnings()) out.println("Hinweis: " + w);
    }

    static String formatRounded(WellMeasure m, String unit) {
        if (m == null || m.isUnknown()) return "unbekannt";
        String qual = m.isEstimated() ? "geschätzt" : "gemessen";
        if (m.interval()) {
            String min = m.min().setScale(0, RoundingMode.HALF_UP).toPlainString();
            String max = m.max().setScale(0, RoundingMode.HALF_UP).toPlainString();
            return qual + " " + min + " bis " + max + " " + unit;
        }
        String val = m.min().setScale(0, RoundingMode.HALF_UP).toPlainString();
        return qual + " " + val + " " + unit;
    }
}
