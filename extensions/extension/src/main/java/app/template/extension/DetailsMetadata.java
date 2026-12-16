package app.template.extension;

/** APK n15.i supplies VideoModel.duration to gm4.d, which divides by 3600 and 60: the field contains seconds. */
final class DetailsMetadata {
    private DetailsMetadata() {}

    static String trailing(Boolean tv, String episodeLabel, String durationSeconds, boolean arabic) {
        if (tv == null) return ""; // no "season 0" while identifying the title
        if (tv) return episodeLabel == null ? "" : episodeLabel.trim();
        return duration(durationSeconds, arabic);
    }

    static String duration(String raw, boolean arabic) {
        if (raw == null || raw.trim().isEmpty()) return "";
        // The original formatter accepts a decimal number of seconds.
        try {
            double seconds = Double.parseDouble(raw.trim());
            if (Double.isNaN(seconds) || Double.isInfinite(seconds) || seconds < 1 || seconds > Long.MAX_VALUE)
                return "";
            long whole = (long)seconds;
            long hours = whole / 3600;
            long minutes = (whole % 3600) / 60;
            if (hours == 0 && minutes == 0) return whole + (arabic ? "ث" : "s");
            String h = hours > 0 ? hours + (arabic ? "س" : "h") : "";
            String m = minutes > 0 ? minutes + (arabic ? "د" : "m") : "";
            return h.isEmpty() ? m : m.isEmpty() ? h : h + " " + m;
        } catch (NumberFormatException ignored) {
            return "";
        }
    }
}
