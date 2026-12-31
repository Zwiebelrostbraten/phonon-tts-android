package ai.gradium.phonon.tts;

/** Runs on real Android ICU, also executable via app_process without touching installed models. */
public final class MeasureChecks {
    private static void check(boolean ok, String detail) {
        if (!ok) throw new AssertionError(detail);
    }
    public static void main(String[] args) {
        for (String code : "en de fr es pt hi ar nl fi it ja ko no pl sv".split(" ")) {
            SpokenMeasures reader = new SpokenMeasures(code);
            String decimal = ",de,fr,es,pt,nl,fi,it,no,pl,sv,".contains("," + code + ",") ? "2,05" : "2.05";
            String result = reader.apply("1 kg; 2kg; 1/2 kg; 3½ km; 4.5°C; 90km/h; 15%; 12kWh; 500ml; 1h 30min; " + decimal);
            System.out.println(code + ": " + result);
            for (String token : new String[]{"kg", "1/2", "½", "°C", "km/h", "%", "kWh", "500ml", decimal})
                check(!result.contains(token), code + " unexpanded: " + token);
            String untouched = "https://example.org/1.5kg 10.0.0.1 2026-03-04 A123kg v1.2.3 05:30 3/4/26 1234567890123456 42mystery name.2@site.org";
            check(untouched.equals(reader.apply(untouched)), reader.apply(untouched));
            check(reader.apply("42").equals("42"), code);
            String date = reader.apply("31/12/2026");
            check(!date.contains("/"), date);
            check(reader.apply("31/02/2026").equals("31/02/2026"), "invalid date");
            System.out.println("date " + code + ": " + date);
        }
        check(new SpokenMeasures("hi").apply("५kg").contains("किलोग्राम"), "Hindi digits");
        check(new SpokenMeasures("ar").apply("٣٫٥kg").contains("فاصلة"), "Arabic decimal");
        check(new SpokenMeasures("en").apply("11/2 kg").equals("11/2 kg"), "improper fraction");
        check(new SpokenMeasures("en").apply("3.5 stars").equals("3 point five stars"), "decimal followed by short word");
        check(new SpokenMeasures("en").apply("5MB/s").equals("5MB/s"), "compound unit boundary");
        SpokenMeasures de = new SpokenMeasures("de");
        check(de.apply("1.234,50 kg").contains("1234 Komma fünf null Kilogramm"), de.apply("1.234,50 kg"));
        check(de.apply("1,5 km").contains("1 Komma fünf Kilometer"), de.apply("1,5 km"));
        check(de.apply("−5 °C").contains("minus 5"), de.apply("−5 °C"));
        SpokenMeasures en = new SpokenMeasures("en");
        check(en.apply("1,234.50 kg").contains("1234 point five zero kilograms"), en.apply("1,234.50 kg"));
        check(en.apply("1m 39s").equals("1 minute 39 seconds"), en.apply("1m 39s"));
        check(new SpokenMeasures("en", "USA").apply("03/04/2026").contains("March"), "US date");
        check(new SpokenMeasures("en", "GBR").apply("03/04/2026").contains("April"), "UK date");
        check(en.apply("1m").equals("1 meter"), en.apply("1m"));
        check(en.apply("1 1/2 kg").equals("1 point five kilograms"), en.apply("1 1/2 kg"));
        check(en.apply("1/3 kg").equals("1/3 kg"), "unsupported fraction");
        check(en.apply("v1.2 1.2.3 8/12/2026").equals("v1.2 1.2.3 8/12/2026"), "identifiers");
        System.out.println("PASS: measures and number boundaries in all 15 languages");
    }
}
