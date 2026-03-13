import java.util.regex.Pattern;

/**
 * Hjälpklass för HTML-sanering.'
 * 
 * @author Chris Pilegård'
 */
public class HtmlUtility {
    private static final Pattern HTML_PATTERN = Pattern.compile("<.*?>");

    /**
     * Kontrollerar om texten innehåller HTML-taggar.
     * Om så är fallet ersätts texten med "censur".
     * 
     * @param input text att kontrollera.
     * @return sanerad text.
     */
    public static String sanitize(String input){
        if (input == null){
            return "";
        }
        if (HTML_PATTERN.matcher(input).find()){
            return "censur";
        }
        return input;
    }
}