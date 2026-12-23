package at.grundwasser.measurements;

import at.grundwasser.well.WellException;
import at.grundwasser.well.WellMeasure;
import at.grundwasser.well.WellTimeline;

import java.time.*;
import java.util.*;
import static at.grundwasser.measurements.ManualMeasurements.*;

public record MeasurementService(Store store, ProfileSource profiles, String wellId, Clock clock) {
    public record Row(Revision reading, MeasurementView view, WellMeasure change) {}
    public record Snapshot(List<Row> rows, String etag) {}

    private Optional<Stored> current() {
        var current = store.read();
        if (wellId == null || wellId.isBlank() ||
                current.isPresent() && !wellId.equals(current.get().series().wellId()))
            throw new WellException("WELL_ID_MISMATCH");
        return current;
    }

    public Snapshot read() {
        var current = current();
        if (current.isEmpty()) return new Snapshot(List.of(), null);
        var timeline = profiles.current().map(p -> {
            if (!wellId.equals(p.profile().wellId())) throw new WellException("WELL_ID_MISMATCH");
            return new WellTimeline(p.profile());
        }).orElse(null);
        List<Row> rows = new ArrayList<>();
        MeasurementView previous = null;
        for (var day : current.get().series().days()) {
            var reading = day.current();
            var view = MeasurementView.calculate(timeline, day.date(), reading.depthMetres());
            rows.add(new Row(reading, view, view.changeCm(previous)));
            previous = view;
        }
        Collections.reverse(rows);
        return new Snapshot(rows, current.get().eTag());
    }

    public void save(String mode, String date, String time, String depth, String match, String none) {
        if (match == null && none == null) throw new WellException("PRECONDITION_REQUIRED");
        if (none != null && (match != null || !"*".equals(none)) || "*".equals(match))
            throw new WellException("INVALID_PRECONDITION");
        if (!Set.of("create", "correct").contains(mode)) throw new WellException("INVALID_MODE");
        if (!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) throw new WellException("INVALID_DATE","date");
        if (!time.matches("[0-9]{2}:[0-9]{2}")) throw new WellException("INVALID_TIME","time");
        if (!depth.matches("[0-9]+([.,][0-9]+)?")) throw new WellException("INVALID_DEPTH","depthM");
        var csvDate = date.substring(8) + "." + date.substring(5,7) + "." + date.substring(0,4);
        var csvDepth = depth.replace('.', ',').replaceFirst("^0+(?=[0-9])", "");
        var parsed = parse(HEADER + "\n" + csvDate + ";" + time + ";" + csvDepth);
        if (!parsed.valid()) {
            var code = parsed.errors().get(0).code();
            throw new WellException(code, "INVALID_DATE".equals(code) ? "date" : "time");
        }
        var incoming = revision(parsed.rows().get(0), clock, "pegel");
        var snapshot = current();
        if (snapshot.isEmpty() ? none == null : !snapshot.get().eTag().equals(match))
            throw new WellException("CONFLICT");
        var series = snapshot.map(Stored::series).orElse(new Series(wellId, List.of()));
        boolean exists = series.days().stream().anyMatch(day -> day.date().equals(incoming.date()));
        if (exists != mode.equals("correct")) throw new WellException(exists ? "DUPLICATE_DAY" : "DAY_NOT_FOUND");
        var next = merge(series, wellId, List.of(incoming));
        if (next.equals(series)) return;
        if (snapshot.isEmpty()) store.create(next);
        else store.replace(next, match);
    }
}
