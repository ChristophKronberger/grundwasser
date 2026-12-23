package at.grundwasser.importer;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import static at.grundwasser.importer.Observation.*;

public final class Sources {
    private static final URI EXPORT = URI.create("https://data.ooe.gv.at/files/Hydro/HDOOE_Export_GWS.zrxp");
    private static final DateTimeFormatter ZRXP = format("uuuuMMddHHmmss");
    private static final DateTimeFormatter CSV = format("dd.MM.uuuu HH:mm:ss");

    private static DateTimeFormatter format(String pattern) {
        return DateTimeFormatter.ofPattern(pattern).withResolverStyle(ResolverStyle.STRICT);
    }

    public static byte[] download() throws IOException, InterruptedException {
        try (var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL).build()) {
            var request = HttpRequest.newBuilder(EXPORT).timeout(Duration.ofSeconds(30)).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() != 200) throw new IOException("DOWNLOAD_FAILED");
            return response.body();
        }
    }

    public static List<Observation> parse(String source, byte[] raw, Stations stations, Instant retrieved) {
        String data;
        try {
            data = StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(raw)).toString();
        } catch (CharacterCodingException e) {
            data = new String(raw, Charset.forName("windows-1252"));
        }
        try {
            var rows = switch (source) {
                case "ooe" -> zrxp(data, stations, retrieved);
                case "ehyd" -> csv(data, stations, retrieved);
                default -> throw new IllegalArgumentException();
            };
            if (rows.isEmpty()) throw new IllegalArgumentException("STATION_MISMATCH");
            return rows;
        } catch (RuntimeException e) {
            if ("STATION_MISMATCH".equals(e.getMessage())) throw new IllegalArgumentException("STATION_MISMATCH");
            throw new IllegalArgumentException("INVALID_EXPORT");
        }
    }

    private static List<Observation> zrxp(String data, Stations stations, Instant retrieved) {
        var rows = new ArrayList<Observation>();
        String id = null;
        var headers = new HashSet<String>();
        for (String line : data.split("\\R")) {
            if (line.isBlank() || line.startsWith("##")) continue;
            if (line.startsWith("#")) {
                for (String token : line.split("\\|\\*\\|")) {
                    String field = token.trim().replaceFirst("^#", "");
                    if (field.startsWith("SANR")) {
                        headers.clear();
                        id = field.substring(4);
                    }
                    headers.add(field);
                }
            } else if (id != null && stations.includes(id)) {
                if (!headers.containsAll(List.of("CNAMEGWS", "TZUTC+1", "CUNITm", "RINVAL-777",
                        "LAYOUT(timestamp,value,status)"))) throw new IllegalArgumentException();
                String[] fields = line.trim().split("\\s+");
                if (fields.length < 2 || fields.length > 3) throw new IllegalArgumentException();
                var key = new Key(id, Series.OOE, LocalDateTime.parse(fields[0], ZRXP));
                var number = new BigDecimal(fields[1]);
                rows.add(new Observation(key, number.compareTo(BigDecimal.valueOf(-777)) == 0 ? null : number,
                        fields.length == 3 ? fields[2] : "", retrieved));
            }
        }
        return rows;
    }

    private static List<Observation> csv(String data, Stations stations, Instant retrieved) {
        var lines = data.lines().toList();
        int start = lines.indexOf("Werte:");
        var meta = new HashMap<String, String>();
        for (String line : lines.subList(0, start)) {
            String[] pair = line.split(";", 2);
            if (pair.length != 2) continue;
            String name = pair[0].strip();
            if (meta.put(name, pair[1].strip()) != null && name.equals("HZB-Nummer:")) {
                throw new IllegalArgumentException("STATION_MISMATCH");
            }
        }
        String id = meta.get("HZB-Nummer:");
        stations.require(id);
        if (!"m ü.A.".equals(meta.get("Einheit:"))) throw new IllegalArgumentException();
        String type = meta.get("Exportzeitreihe:");
        Series series;
        if (type.startsWith("GWS,I,Mit,M,1,")) series = Series.MONTH;
        else if (type.startsWith("GWS,M,Min,J,1,")) series = Series.MINIMUM;
        else if (type.startsWith("GWS,M,Max,J,1,")) series = Series.MAXIMUM;
        else throw new IllegalArgumentException();
        var rows = new ArrayList<Observation>();
        for (String line : lines.subList(start + 1, lines.size())) {
            if (line.isBlank()) continue;
            String[] fields = line.split(";", 3);
            var key = new Key(id, series, LocalDateTime.parse(fields[0].trim(), CSV));
            String number = fields[1].trim();
            String status = meta.getOrDefault("Exportqualität:", "");
            if (fields.length == 3) status += " " + fields[2].trim();
            rows.add(new Observation(key, number.equals("Lücke") ? null : new BigDecimal(number.replace(',', '.')),
                    status.strip(), retrieved));
        }
        return rows;
    }
}
