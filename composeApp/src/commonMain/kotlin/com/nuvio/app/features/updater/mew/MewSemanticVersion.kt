package com.nuvio.app.features.updater

private val semanticVersionPattern = Regex(
    "^(\\d+)\\.(\\d+)\\.(\\d+)" +
        "(?:-([0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*))?" +
        "(?:\\+[0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*)?$"
)

internal fun VersionUtils.parse(raw: String?): SemanticVersion? {
    val match = semanticVersionPattern.matchEntire(normalize(raw)) ?: return null
    return SemanticVersion(
        major = match.groupValues[1].toLongOrNull() ?: return null,
        minor = match.groupValues[2].toLongOrNull() ?: return null,
        patch = match.groupValues[3].toLongOrNull() ?: return null,
        prerelease = match.groupValues[4]
            .takeIf(String::isNotEmpty)
            ?.split('.')
            .orEmpty()
    )
}

internal fun VersionUtils.isPrerelease(raw: String?): Boolean = parse(raw)?.prerelease?.isNotEmpty() == true

internal fun VersionUtils.isSameBaseVersion(left: String?, right: String?): Boolean {
    val leftVersion = parse(left) ?: return false
    val rightVersion = parse(right) ?: return false
    return leftVersion.major == rightVersion.major &&
        leftVersion.minor == rightVersion.minor &&
        leftVersion.patch == rightVersion.patch
}
