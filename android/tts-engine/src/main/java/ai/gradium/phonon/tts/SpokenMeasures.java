package ai.gradium.phonon.tts;

import android.icu.text.MeasureFormat;
import android.icu.text.NumberFormat;
import android.icu.util.Measure;
import android.icu.util.MeasureUnit;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static android.icu.util.MeasureUnit.*;

/** Request-local CLDR formatting. Leave whole numbers to Phonon's own language rules. */
final class SpokenMeasures {
    private static final Map<String, MeasureUnit> UNITS = new HashMap<>();
    private static final Map<String, String[]> WORDS = new HashMap<>();
    static {
        unit(KILOGRAM,"kg"); unit(GRAM,"g"); unit(MILLIGRAM,"mg"); unit(MICROGRAM,"µg","μg");
        unit(LITER,"L","l"); unit(MILLILITER,"mL","ml"); unit(CENTILITER,"cl","cL");
        unit(METER,"m"); unit(CENTIMETER,"cm"); unit(MILLIMETER,"mm"); unit(KILOMETER,"km");
        unit(SQUARE_METER,"m²","m2"); unit(CUBIC_METER,"m³","m3"); unit(KILOMETER_PER_HOUR,"km/h");
        unit(METER_PER_SECOND,"m/s"); unit(MILE_PER_HOUR,"mph"); unit(CELSIUS,"°C"); unit(FAHRENHEIT,"°F");
        unit(HOUR,"h"); unit(MINUTE,"min"); unit(SECOND,"s"); unit(MILLISECOND,"ms");
        unit(HERTZ,"Hz"); unit(KILOHERTZ,"kHz"); unit(MEGAHERTZ,"MHz"); unit(GIGAHERTZ,"GHz");
        unit(KILOWATT_HOUR,"kWh"); unit(WATT,"W"); unit(KILOWATT,"kW"); unit(AMPERE,"A"); unit(VOLT,"V");
        unit(KILOCALORIE,"kcal"); unit(KILOBYTE,"KB","kB"); unit(MEGABYTE,"MB"); unit(GIGABYTE,"GB"); unit(TERABYTE,"TB");
        // Decimal point, sign, percent, then individual digits: keep trailing zeroes audible.
        words("en","point minus percent zero one two three four five six seven eight nine");
        words("de","Komma minus Prozent null eins zwei drei vier fünf sechs sieben acht neun");
        words("fr","virgule moins pour_cent zéro un deux trois quatre cinq six sept huit neuf");
        words("es","coma menos por_ciento cero uno dos tres cuatro cinco seis siete ocho nueve");
        words("pt","vírgula menos por_cento zero um dois três quatro cinco seis sete oito nove");
        words("it","virgola meno per_cento zero uno due tre quattro cinque sei sette otto nove");
        words("nl","komma min procent nul één twee drie vier vijf zes zeven acht negen");
        words("pl","przecinek minus procent zero jeden dwa trzy cztery pięć sześć siedem osiem dziewięć");
        words("no","komma minus prosent null én to tre fire fem seks sju åtte ni");
        words("sv","komma minus procent noll ett två tre fyra fem sex sju åtta nio");
        words("fi","pilkku miinus prosenttia nolla yksi kaksi kolme neljä viisi kuusi seitsemän kahdeksan yhdeksän");
        words("ar","فاصلة سالب بالمئة صفر واحد اثنان ثلاثة أربعة خمسة ستة سبعة ثمانية تسعة");
        words("hi","दशमलव ऋण प्रतिशत शून्य एक दो तीन चार पाँच छह सात आठ नौ");
        words("ja","点 マイナス パーセント ゼロ 一 二 三 四 五 六 七 八 九");
        words("ko","점 마이너스 퍼센트 영 일 이 삼 사 오 육 칠 팔 구");
    }
    private static void words(String code, String sequence) { WORDS.put(code, sequence.split(" ")); }
    private static void unit(MeasureUnit unit, String... names) { for (String name : names) UNITS.put(name, unit); }
    private static final String SPACE = "[ \\u00a0\\u202f]";
    private static final String FRACTION = "(?:1/2|1/4|3/4|[¼½¾])";
    private static final String NUMBER = "(?:[0-9]{1,6}(?:[¼½¾]|" + SPACE + FRACTION + ")" + "|" + FRACTION +
            "|[0-9]{1,3}(?:[.,\\u00a0\\u202f][0-9]{3}){1,3}[.,][0-9]{1,6}|[0-9]{1,12}(?:[.,٫][0-9]{1,8})?)";
    private static String symbols() {
        StringBuilder alternatives = new StringBuilder("[%٪]");
        for (String key : UNITS.keySet()) alternatives.append('|').append(Pattern.quote(key));
        return alternatives.toString();
    }
    private static final Pattern TOKENS = Pattern.compile(
            "(?:https?://|www\\.)\\S+|(?<![\\p{L}\\p{N}_@/.:,+−-])([−-]?)(" + NUMBER + ")" +
            "(?:" + SPACE + "?(" + symbols() + "))?" +
            "(?![\\p{L}\\p{N}_@/]|[.:,−-][0-9])");
    private static final Pattern DIGITS = Pattern.compile("[0-9٠-٩۰-۹०-९０-９]");
    private static String asciiDigits(String raw) {
        StringBuilder result = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            int digit = Character.digit(c, 10);
            if (digit >= 0) result.append(digit); else result.append(c);
        }
        return result.toString();
    }
    private static final Pattern DURATION = Pattern.compile("(?<![\\p{L}\\p{N}./])([0-9]{1,3})m[ ]?([0-5]?[0-9])s(?![\\p{L}\\p{N}])");
    private static final Pattern NUMERIC = Pattern.compile("[0-9٠-٩۰-۹०-९]+(?:[.,٫][0-9٠-٩۰-۹०-९]+)?");
    private final String[] words;
    private final boolean comma;
    private final Locale locale;
    private MeasureFormat formatter;
    private java.text.DateFormat dateFormat;
    private static final Pattern DATES = Pattern.compile(
            "(?:https?://|www\\.)\\S+|(?<![\\p{L}\\p{N}/_.])([0-9]{1,2})/([0-9]{1,2})/([12][0-9]{3})(?![\\p{L}\\p{N}/_])");
    SpokenMeasures(String code) { this(code, ""); }
    SpokenMeasures(String code, String region) {
        words = WORDS.get(code);
        if ("en".equals(code) && ("USA".equalsIgnoreCase(region) || "US".equalsIgnoreCase(region))) locale = Locale.US;
        else if ("en".equals(code) && ("GBR".equalsIgnoreCase(region) || "GB".equalsIgnoreCase(region))) locale = Locale.UK;
        else locale = Locale.forLanguageTag(code.equals("no") ? "nb" : code);
        comma = ",de,fr,es,pt,nl,fi,it,no,pl,sv,".contains("," + code + ",");
    }
    private String dates(String text) {
        if (text.indexOf('/') < 0) return text;
        Matcher dates = DATES.matcher(text);
        StringBuffer out = new StringBuffer();
        while (dates.find()) {
            if (dates.group(1) == null) continue;
            int a = Integer.parseInt(dates.group(1)), b = Integer.parseInt(dates.group(2));
            // Avoid guessing between US and UK order for untagged English speech.
            if (a <= 12 && b <= 12 && locale.equals(Locale.ENGLISH)) continue;
            boolean monthFirst = b > 12 || (a <= 12 && locale.equals(Locale.US));
            java.util.GregorianCalendar calendar = new java.util.GregorianCalendar(java.util.TimeZone.getTimeZone("UTC"));
            calendar.clear();
            calendar.setLenient(false);
            calendar.set(Integer.parseInt(dates.group(3)), (monthFirst ? a : b) - 1, monthFirst ? b : a);
            if (dateFormat == null) {
                dateFormat = java.text.DateFormat.getDateInstance(java.text.DateFormat.LONG, locale);
                dateFormat.setTimeZone(calendar.getTimeZone());
            }
            try {
                dates.appendReplacement(out, Matcher.quoteReplacement(dateFormat.format(calendar.getTime())));
            } catch (IllegalArgumentException invalidDate) { /* preserve original */ }
        }
        dates.appendTail(out);
        return out.toString();
    }
    String apply(String input) {
        if (words == null || input.length() > 16384) return input;
        if (!DIGITS.matcher(input).find() && input.indexOf('½') < 0 && input.indexOf('¼') < 0 && input.indexOf('¾') < 0) return input;
        String text = DURATION.matcher(dates(asciiDigits(input))).replaceAll("$1 min $2 s");
        Matcher match = TOKENS.matcher(text);
        StringBuffer out = new StringBuffer();
        while (match.find()) {
            if (match.group(1) == null) continue;
            String result = expand(match.group(2), match.group(3));
            if (result == null) continue;
            if (!match.group(1).isEmpty()) result = words[1] + " " + result;
            match.appendReplacement(out, Matcher.quoteReplacement(result));
            if (out.length() > 16384) return input;
        }
        match.appendTail(out);
        return out.length() > 16384 ? input : out.toString();
    }
    private String expand(String raw, String symbol) {
        boolean percent = "%".equals(symbol) || "٪".equals(symbol);
        MeasureUnit unit = symbol == null ? null : UNITS.get(symbol);
        if (symbol != null && !percent && unit == null) return null;
        String value = canonical(raw, symbol != null);
        if (value == null || (symbol == null && value.indexOf('.') < 0)) return null;
        int dot = value.indexOf('.');
        String number = value;
        if (dot >= 0) {
            StringBuilder spoken = new StringBuilder(value.substring(0, dot)).append(' ').append(words[0]);
            for (int i = dot + 1; i < value.length(); i++) spoken.append(' ').append(words[3 + value.charAt(i) - '0']);
            number = spoken.toString();
        }
        if (percent) {
            if (locale.getLanguage().equals("fi") && value.equals("1")) return "1 prosentti";
            return number + " " + words[2].replace('_', ' ');
        }
        if (unit == null) return number;
        if (formatter == null) {
            NumberFormat nf = NumberFormat.getNumberInstance(locale);
            nf.setGroupingUsed(false);
            nf.setMaximumFractionDigits(8);
            formatter = MeasureFormat.getInstance(locale, MeasureFormat.FormatWidth.WIDE, nf);
        }
        String localized = formatter.formatMeasures(new Measure(new BigDecimal(value), unit));
        // Some languages express one or two directly through a singular/dual unit form.
        return NUMERIC.matcher(localized).replaceFirst(Matcher.quoteReplacement(number));
    }
    private String canonical(String raw, boolean hasUnit) {
        for (String suffix : new String[]{"1/2", "1/4", "3/4", "½", "¼", "¾"}) {
            if (!raw.endsWith(suffix)) continue;
            if (!hasUnit) return null;
            String whole = raw.substring(0, raw.length() - suffix.length()).replace('\u00a0',' ').replace('\u202f',' ').trim();
            return (whole.isEmpty() ? "0" : whole) + (suffix.equals("1/2") || suffix.equals("½") ? ".5" : suffix.equals("1/4") || suffix.equals("¼") ? ".25" : ".75");
        }
        if (raw.length() > 1 && raw.charAt(0) == '0' && Character.isDigit(raw.charAt(1))) return null;
        int split = Math.max(raw.lastIndexOf('٫'), Math.max(raw.lastIndexOf('.'), raw.lastIndexOf(',')));
        if (split < 0) return raw;
        String whole = raw.substring(0, split), digits = raw.substring(split + 1);
        char separator = raw.charAt(split);
        if (whole.indexOf(separator) >= 0) return null;
        boolean nativeSeparator = separator == (comma ? ',' : '.') || separator == '٫';
        if (!nativeSeparator && digits.length() == 3 && whole.length() <= 3 && !whole.equals("0"))
            return hasUnit ? whole + digits : null;
        if (!nativeSeparator && !hasUnit) return null;
        return whole.replace(",", "").replace(".", "").replace("\u00a0", "").replace("\u202f", "") + "." + digits;
    }
}
