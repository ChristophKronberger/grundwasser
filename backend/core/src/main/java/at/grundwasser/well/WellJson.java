package at.grundwasser.well;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * Parses and serializes private well profiles and stored revisions without leaking raw values in errors.
 */
public final class WellJson {
    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private WellJson() {}

    public record WellRevision(String revisionId, Instant recordedAt, WellProfile profile) {}

    static WellProfile parseProfile(Path path) throws IOException {
        return parseProfile(Files.readString(path, StandardCharsets.UTF_8));
    }

    static WellProfile parseProfile(String json) {
        JsonNode root = readObject(json);
        return parseProfileNode(root);
    }

    static WellRevision parseRevision(String json) {
        JsonNode root = readObject(json);
        if (!root.has("profile") || !root.get("profile").isObject()) {
            throw new WellException("MISSING_FIELD", "profile");
        }
        String revisionId = textOrNull(root, "revisionId");
        String recordedAtRaw = textOrNull(root, "recordedAt");
        Instant recordedAt;
        try {
            recordedAt = recordedAtRaw == null ? null : Instant.parse(recordedAtRaw);
        } catch (DateTimeParseException e) {
            throw new WellException("INVALID_TIMESTAMP", "recordedAt");
        }
        return new WellRevision(revisionId, recordedAt, parseProfileNode(root.get("profile")));
    }

    static String writeProfile(WellProfile profile) {
        try {
            return MAPPER.writeValueAsString(toProfileNode(profile));
        } catch (JsonProcessingException e) {
            throw new WellException("SERIALIZATION_FAILED");
        }
    }

    public record EditRequest(String action, WellProfile.WellState phase) {}

    public static EditRequest parseEditRequest(String json) {
        var root = readObject(json);
        var phase = root.get("phase");
        if (phase == null || !phase.isObject()) throw new WellException("MISSING_FIELD", "phase");
        var fields = java.util.Set.of("gueltigAb", "grund", "bauart", "material",
                "messpunktBeschreibung", "tiefe", "pumpenoberkante", "ansaugkante", "innendurchmesser");
        var names = phase.fieldNames();
        while (names.hasNext()) {
            if (!fields.contains(names.next())) throw new WellException("INVALID_FIELD");
        }
        return new EditRequest(textOrNull(root, "action"), parseState(phase));
    }

    public static String writeEditableProfile(WellProfile profile, java.time.Clock clock) {
        var normalized = WellValidator.validate(profile).profile();
        ObjectNode root = MAPPER.createObjectNode();
        var current = WellProfileEditor.currentDate(normalized, clock);
        if (current == null) root.putNull("aktuellGueltigAb");
        else root.put("aktuellGueltigAb", current.toString());
        var states = root.putArray("zustaende");
        for (var state : normalized.states()) {
            var node = toStateNode(state);
            node.retain("gueltigAb", "grund", "bauart", "material", "messpunktBeschreibung",
                    "tiefe", "pumpenoberkante", "ansaugkante", "innendurchmesser");
            states.add(node);
        }
        return root.toString();
    }

    static String writeRevision(WellRevision revision) {
        ObjectNode root = MAPPER.createObjectNode();
        if (revision.revisionId() != null) root.put("revisionId", revision.revisionId());
        if (revision.recordedAt() != null) root.put("recordedAt", revision.recordedAt().toString());
        root.set("profile", toProfileNode(revision.profile()));
        try {
            return MAPPER.writeValueAsString(root);
        } catch (JsonProcessingException e) {
            throw new WellException("SERIALIZATION_FAILED");
        }
    }

    private static JsonNode readObject(String json) {
        if (json == null || json.isBlank()) throw new WellException("INVALID_JSON");
        try {
            JsonNode root = MAPPER.readTree(json);
            if (root == null || !root.isObject()) throw new WellException("INVALID_JSON");
            return root;
        } catch (WellException e) {
            throw e;
        } catch (Exception e) {
            throw new WellException("INVALID_JSON");
        }
    }

    private static WellProfile parseProfileNode(JsonNode root) {
        Integer schemaVersion = intOrNull(root, "schemaVersion");
        String wellId = textOrNull(root, "brunnenId");
        JsonNode statesNode = root.get("zustaende");
        List<WellProfile.WellState> states;
        if (statesNode == null || statesNode.isNull()) {
            states = List.of();
        } else if (!statesNode.isArray()) {
            throw new WellException("INVALID_TYPE", "zustaende");
        } else {
            states = new ArrayList<>(statesNode.size());
            for (JsonNode s : statesNode) {
                if (!s.isObject()) throw new WellException("INVALID_TYPE", "zustaende");
                states.add(parseState(s));
            }
        }
        return new WellProfile(schemaVersion, wellId, List.copyOf(states));
    }

    private static WellProfile.WellState parseState(JsonNode node) {
        LocalDate validFrom = dateOrNull(node, "gueltigAb");
        String reason = textOrNull(node, "grund");
        String constructionType = textOrNull(node, "bauart");
        String material = textOrNull(node, "material");
        String measuringPointId = textOrNull(node, "messpunktId");
        String measuringPointDescription = textOrNull(node, "messpunktBeschreibung");
        WellMeasure depth = parseMeasure(node, "tiefe");
        WellMeasure pumpTop = parseMeasure(node, "pumpenoberkante");
        WellMeasure suctionTop = parseMeasure(node, "ansaugkante");
        WellMeasure innerDiameter = parseMeasure(node, "innendurchmesser");
        WellProfile.Elevation elevation = parseElevation(node, "seehoehe");
        WellMeasure heightAboveGround = parseMeasure(node, "hoeheUeberGelaende");
        WellProfile.Location location = parseLocation(node, "standort");
        return new WellProfile.WellState(
                validFrom, reason, constructionType, material,
                measuringPointId, measuringPointDescription,
                depth, pumpTop, suctionTop, innerDiameter,
                elevation, heightAboveGround, location
        );
    }

    private static WellMeasure parseMeasure(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        if (node == null || node.isNull()) return WellMeasure.unknown();
        if (!node.isObject()) throw new WellException("INVALID_TYPE", field);
        if (node.isEmpty()) return WellMeasure.unknown();

        String qRaw = textOrNull(node, "qualitaet");
        WellMeasure.Quality quality = parseQuality(qRaw, field);

        boolean hasWert = node.has("wert") && !node.get("wert").isNull();
        boolean hasMin = node.has("min") && !node.get("min").isNull();
        boolean hasMax = node.has("max") && !node.get("max").isNull();

        if (hasWert && (hasMin || hasMax)) {
            throw new WellException("AMBIGUOUS_MEASURE", field);
        }
        if (hasWert) {
            BigDecimal wert = decimalOrNull(node, "wert", field);
            return new WellMeasure(quality, wert, wert, false);
        }
        if (hasMin || hasMax) {
            BigDecimal min = decimalOrNull(node, "min", field);
            BigDecimal max = decimalOrNull(node, "max", field);
            return new WellMeasure(quality, min, max, true);
        }
        if (quality == null) return WellMeasure.unknown();
        return new WellMeasure(quality, null, null, false);
    }

    private static WellMeasure.Quality parseQuality(String qRaw, String field) {
        if (qRaw == null) return null;
        return switch (qRaw) {
            case "gemessen" -> WellMeasure.Quality.MEASURED;
            case "geschaetzt" -> WellMeasure.Quality.ESTIMATED;
            default -> throw new WellException("INVALID_QUALITY", field);
        };
    }

    private static WellProfile.Elevation parseElevation(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        if (node == null || node.isNull()) return null;
        if (!node.isObject()) throw new WellException("INVALID_TYPE", field);
        if (node.isEmpty()) return null;
        String ref = textOrNull(node, "bezug");
        WellMeasure measure = parseMeasure(parent, field);
        if (measure.isUnknown() && ref == null) return null;
        return new WellProfile.Elevation(measure, ref);
    }

    private static WellProfile.Location parseLocation(JsonNode parent, String field) {
        JsonNode node = parent.get(field);
        if (node == null || node.isNull()) return null;
        if (!node.isObject()) throw new WellException("INVALID_TYPE", field);
        if (node.isEmpty()) return null;
        BigDecimal lat = decimalOrNull(node, "lat", field);
        BigDecimal lon = decimalOrNull(node, "lon", field);
        String ref = textOrNull(node, "bezug");
        if (lat == null && lon == null && ref == null) return null;
        return new WellProfile.Location(lat, lon, ref);
    }

    private static Integer intOrNull(JsonNode parent, String field) {
        JsonNode n = parent.get(field);
        if (n == null || n.isNull()) return null;
        if (!n.isIntegralNumber() || !n.canConvertToInt()) {
            throw new WellException("INVALID_TYPE", field);
        }
        return n.asInt();
    }

    private static String textOrNull(JsonNode parent, String field) {
        JsonNode n = parent.get(field);
        if (n == null || n.isNull()) return null;
        if (!n.isTextual()) throw new WellException("INVALID_TYPE", field);
        String stripped = n.asText().strip();
        return stripped.isEmpty() ? null : stripped;
    }

    private static LocalDate dateOrNull(JsonNode parent, String field) {
        String text = textOrNull(parent, field);
        if (text == null) return null;
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new WellException("INVALID_DATE", field);
        }
    }

    private static BigDecimal decimalOrNull(JsonNode parent, String key, String fieldForError) {
        JsonNode n = parent.get(key);
        if (n == null || n.isNull()) return null;
        if (!n.isNumber()) throw new WellException("INVALID_NUMBER", fieldForError);
        try {
            return n.decimalValue();
        } catch (RuntimeException e) {
            throw new WellException("INVALID_NUMBER", fieldForError);
        }
    }

    private static ObjectNode toProfileNode(WellProfile profile) {
        ObjectNode root = MAPPER.createObjectNode();
        if (profile.schemaVersion() != null) root.put("schemaVersion", profile.schemaVersion());
        if (profile.wellId() != null) root.put("brunnenId", profile.wellId());
        ArrayNode arr = root.putArray("zustaende");
        if (profile.states() != null) {
            for (var s : profile.states()) {
                arr.add(toStateNode(s));
            }
        }
        return root;
    }

    private static ObjectNode toStateNode(WellProfile.WellState s) {
        ObjectNode n = MAPPER.createObjectNode();
        if (s.validFrom() != null) n.put("gueltigAb", s.validFrom().toString());
        if (s.reason() != null) n.put("grund", s.reason());
        if (s.constructionType() != null) n.put("bauart", s.constructionType());
        if (s.material() != null) n.put("material", s.material());
        if (s.measuringPointId() != null) n.put("messpunktId", s.measuringPointId());
        if (s.measuringPointDescription() != null) n.put("messpunktBeschreibung", s.measuringPointDescription());
        if (s.depth() != null && s.depth().isKnown()) n.set("tiefe", toMeasureNode(s.depth()));
        if (s.pumpTop() != null && s.pumpTop().isKnown()) n.set("pumpenoberkante", toMeasureNode(s.pumpTop()));
        if (s.suctionTop() != null && s.suctionTop().isKnown()) n.set("ansaugkante", toMeasureNode(s.suctionTop()));
        if (s.innerDiameter() != null && s.innerDiameter().isKnown()) n.set("innendurchmesser", toMeasureNode(s.innerDiameter()));
        if (s.elevation() != null) {
            ObjectNode elev = toMeasureNode(s.elevation().value());
            if (s.elevation().reference() != null) elev.put("bezug", s.elevation().reference());
            n.set("seehoehe", elev);
        }
        if (s.heightAboveGround() != null && s.heightAboveGround().isKnown()) {
            n.set("hoeheUeberGelaende", toMeasureNode(s.heightAboveGround()));
        }
        if (s.location() != null) {
            ObjectNode loc = MAPPER.createObjectNode();
            if (s.location().lat() != null) loc.put("lat", s.location().lat());
            if (s.location().lon() != null) loc.put("lon", s.location().lon());
            if (s.location().reference() != null) loc.put("bezug", s.location().reference());
            n.set("standort", loc);
        }
        return n;
    }

    private static ObjectNode toMeasureNode(WellMeasure m) {
        ObjectNode n = MAPPER.createObjectNode();
        if (m.quality() != null) {
            n.put("qualitaet", m.quality() == WellMeasure.Quality.MEASURED ? "gemessen" : "geschaetzt");
        }
        if (m.interval()) {
            if (m.min() != null) n.put("min", m.min());
            if (m.max() != null) n.put("max", m.max());
        } else if (m.min() != null) {
            n.put("wert", m.min());
        }
        return n;
    }
}
