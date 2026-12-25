package at.grundwasser.lambda.history;

import at.grundwasser.importer.*;
import java.util.*;
import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static at.grundwasser.lambda.history.HistoryImport.*;

class HistoryImportTest implements Store {
    static final String CSV = """
        HZB-Nummer: ;000001
        Exportzeitreihe: ;GWS,I,Mit,M,1,A,Z,0,,,
        Einheit: ;m ü.A.
        Werte:
        01.01.2032 00:00:00 ;0;
        01.02.2032 00:00:00 ;Lücke;
        01.03.2032 00:00:00 ;101,25;
        """;
    final Map<String,byte[]> files = new HashMap<>();
    final List<Input> reads = new ArrayList<>();
    final List<Observation> rows = new ArrayList<>();
    final Stations stations = new Stations("000001");
    final HistoryImport job = new HistoryImport("test", stations, this);
    String date = "2032-05-01T10:00+02:00";
    String csv = CSV;
    boolean failArchive;

    public FileData read(Input in) {
        reads.add(in);
        return new FileData(csv.getBytes(),date);
    }
    public boolean finished(String key) { return files.containsKey(key); }
    public void put(String key, byte[] bytes) {
        if (failArchive && key.startsWith("archive/")) throw new IllegalStateException("private");
        files.put(key, bytes);
    }
    public String write(Observation row, String hash, String manifest) {
        assertTrue(files.containsKey(manifest));
        assertArrayEquals(csv.getBytes(),files.get("archive/ehyd/"+hash));
        if (rows.size()==1 && interrupt) { interrupt=false; throw new IllegalStateException(); }
        rows.add(row);
        return "WRITTEN";
    }

    void run(String... versions) {
        var event = JSON.createObjectNode();
        var records = event.putArray("Records");
        for (String v : versions) {
            var s3 = records.addObject().put("eventName","ObjectCreated:Put").putObject("s3");
            s3.putObject("bucket").put("name","test");
            s3.putObject("object").put("key",v.startsWith("/") ? v.substring(1) : "incoming/a+b%2Bc.csv")
                    .put("versionId",v);
        }
        job.process(event);
    }
    byte[] first(String prefix) {
        return files.entrySet().stream().filter(e -> e.getKey().startsWith(prefix)).findFirst().orElseThrow().getValue();
    }
    @Test void versions() throws Exception {
        run("1","2","/archive/a.csv","/reports/a.csv","/incoming/a.txt");
        assertEquals(List.of(new Input("incoming/a b+c.csv","1"),new Input("incoming/a b+c.csv","2")),reads);
        assertEquals(5,files.size());
        var report = JSON.readTree(first("reports/"));
        assertEquals("SUCCESS", report.path("status").asText());
        assertEquals("2032-02",report.at("/gaps/0").asText());
        assertEquals(3,report.path("months").size());
        assertEquals("2032-05-01T08:00:00Z",report.path("retrieved").asText());
        assertEquals(digest(CSV.getBytes()),report.path("sha256").asText());
    }
    @Test void rejection() throws Exception {
        date = "2032-05-01T10:00";
        run("1");
        assertEquals("INVALID_RETRIEVED_AT",JSON.readTree(first("reports/")).path("reason").asText());
        date = "2032-05-01T10:00Z";
        csv = CSV.replace("000001","000002");
        run("2");
        assertEquals(2,files.size());
        for (var bytes : files.values()) assertEquals("REJECTED",JSON.readTree(bytes).path("status").asText());
        assertTrue(rows.isEmpty());
    }
    @Test void storageFailure() {
        failArchive = true;
        assertEquals("HISTORY_IMPORT_FAILED",assertThrows(IllegalStateException.class,()->run("1")).getMessage());
        assertTrue(rows.isEmpty());
        assertTrue(files.isEmpty());
    }
    boolean interrupt;
    @Test void recover() throws Exception {
        interrupt=true;
        assertThrows(IllegalStateException.class,()->run("1","2"));
        assertEquals(1,files.keySet().stream().filter(k->k.startsWith("reports/")).count());
        run("1","2");
        assertEquals(3,reads.size());
        assertEquals(2,files.keySet().stream().filter(k->k.startsWith("reports/")).count());
        var manifest = JSON.readTree(first("archive/manifests/"));
        var raw = files.get(manifest.path("archive").asText());
        assertEquals(manifest.path("sha256").asText(),digest(raw));
        var rebuilt = MonthlySeries.parse(raw,stations,Instant.parse(manifest.path("retrieved").asText()));
        assertEquals(rebuilt,rows.subList(rows.size()-3,rows.size()));
    }
    @Test void fiftyYears() throws Exception {
        var data = new StringBuilder(CSV.substring(0,CSV.indexOf("01.01.")));
        var format = java.time.format.DateTimeFormatter.ofPattern("dd.MM.uuuu");
        for (int i=0;i<600;i++)
            data.append(LocalDate.of(1982,1,1).plusMonths(i).format(format)).append(" 00:00:00 ;101,25;ok\n");
        csv = data.toString();
        long start = System.nanoTime();
        run("600");
        long elapsed = System.nanoTime()-start;
        assertEquals(600,rows.size());
        assertEquals(600,JSON.readTree(first("reports/")).at("/counts/WRITTEN").asInt());
        System.out.printf("Synthetic history: 600 months, %d bytes, %d ms%n",csv.getBytes().length,elapsed/1_000_000);
    }
}
