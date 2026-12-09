package com.ashrithlabs.appstore.common.validation;

import com.ashrithlabs.appstore.common.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates version numbers (supporting both SemVer and flexible non-SemVer formats)
 * and compares versions for update detection.
 */
@Component
public class VersionValidator {

    private static final Pattern ALLOWED_VERSION_PATTERN =
            Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._+-]{0,99}$");

    private static final Pattern CORE_NUMERIC_PATTERN =
            Pattern.compile("^[vV]?(\\d+(?:\\.\\d+)*)(?:-([0-9A-Za-z.-]+))?(?:\\+([0-9A-Za-z.-]+))?$");

    public String validateAndNormalize(String versionNumber) {
        if (versionNumber == null || versionNumber.isBlank()) {
            throw new BadRequestException("Version number must not be blank");
        }
        String trimmed = versionNumber.trim();
        if (trimmed.contains("..") || !ALLOWED_VERSION_PATTERN.matcher(trimmed).matches()) {
            throw new BadRequestException(
                    "Invalid version format. Allowed characters: letters, digits, '.', '_', '+', '-' (max 100 chars)");
        }
        return trimmed;
    }

    public boolean isSemanticVersion(String versionNumber) {
        if (versionNumber == null) {
            return false;
        }
        return versionNumber.trim().matches("^[vV]?\\d+\\.\\d+\\.\\d+(?:-[0-9A-Za-z.-]+)?(?:\\+[0-9A-Za-z.-]+)?$");
    }

    /**
     * Determines whether latestVersion is newer than installedVersion.
     * Supports SemVer, dotted numeric versions (e.g. 2026.03.15 or 1.2), and falls back safely for custom formats.
     */
    public boolean isUpdateAvailable(String installedVersion, String latestVersion) {
        if (latestVersion == null || latestVersion.isBlank()) {
            return false;
        }
        if (installedVersion == null || installedVersion.isBlank()) {
            return true;
        }

        String normInstalled = stripLeadingV(installedVersion.trim());
        String normLatest = stripLeadingV(latestVersion.trim());
        if (normInstalled.equalsIgnoreCase(normLatest)) {
            return false;
        }

        Matcher mInstalled = CORE_NUMERIC_PATTERN.matcher(normInstalled);
        Matcher mLatest = CORE_NUMERIC_PATTERN.matcher(normLatest);
        if (mInstalled.matches() && mLatest.matches()) {
            int cmp = compareNumericAndPrerelease(mLatest, mInstalled);
            return cmp > 0;
        }

        // Non-numeric / custom version schemes (e.g. build-12 vs build-15 or release-b vs release-c)
        return !normInstalled.equals(normLatest);
    }

    private int compareNumericAndPrerelease(Matcher left, Matcher right) {
        String[] leftNums = left.group(1).split("\\.");
        String[] rightNums = right.group(1).split("\\.");
        int maxLen = Math.max(leftNums.length, rightNums.length);
        for (int i = 0; i < maxLen; i++) {
            long l = i < leftNums.length ? parseLongSafe(leftNums[i]) : 0L;
            long r = i < rightNums.length ? parseLongSafe(rightNums[i]) : 0L;
            if (l != r) {
                return Long.compare(l, r);
            }
        }

        String leftPre = left.group(2);
        String rightPre = right.group(2);
        if (leftPre == null && rightPre == null) {
            return 0;
        }
        if (leftPre == null) {
            return 1; // Stable > prerelease
        }
        if (rightPre == null) {
            return -1;
        }
        return comparePrerelease(leftPre, rightPre);
    }

    private int comparePrerelease(String leftPre, String rightPre) {
        String[] lParts = leftPre.split("\\.");
        String[] rParts = rightPre.split("\\.");
        int minLen = Math.min(lParts.length, rParts.length);
        for (int i = 0; i < minLen; i++) {
            String l = lParts[i];
            String r = rParts[i];
            boolean lNum = l.chars().allMatch(Character::isDigit);
            boolean rNum = r.chars().allMatch(Character::isDigit);
            if (lNum && rNum) {
                int cmp = Long.compare(parseLongSafe(l), parseLongSafe(r));
                if (cmp != 0) return cmp;
            } else if (lNum != rNum) {
                return lNum ? -1 : 1; // Numeric identifiers have lower precedence than non-numeric
            } else {
                int cmp = l.compareToIgnoreCase(r);
                if (cmp != 0) return cmp;
            }
        }
        return Integer.compare(lParts.length, rParts.length);
    }

    private long parseLongSafe(String part) {
        try {
            return Long.parseLong(part);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private String stripLeadingV(String version) {
        if (version.length() > 1 && (version.charAt(0) == 'v' || version.charAt(0) == 'V')
                && Character.isDigit(version.charAt(1))) {
            return version.substring(1);
        }
        return version;
    }
}
