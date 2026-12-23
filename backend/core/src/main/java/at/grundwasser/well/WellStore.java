package at.grundwasser.well;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Storage contract for versioned private well profiles with optimistic concurrency control.
 */
public interface WellStore {
    record StoredWell(String versionId, String eTag, WellJson.WellRevision revision) {}

    record VersionInfo(String versionId, Instant lastModified, String eTag, boolean latest) {}

    Optional<StoredWell> readCurrent();

    Optional<StoredWell> readVersion(String versionId);

    List<VersionInfo> listVersions();

    String writeIfAbsent(WellJson.WellRevision revision);

    String writeIfMatch(WellJson.WellRevision revision, String expectedETag);
}
