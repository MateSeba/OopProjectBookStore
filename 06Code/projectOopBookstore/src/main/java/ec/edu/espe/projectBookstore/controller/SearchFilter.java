package ec.edu.espe.projectBookstore.controller;

import com.mongodb.client.model.Filters;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.bson.conversions.Bson;

/**
 *
 * @author Mateo Dominguez, Brain Training, @ESPE
 */
public final class SearchFilter {

    private SearchFilter() { }

    public static Bson matching(String text, String... textFields) {
        Pattern pattern = Pattern.compile(Pattern.quote(text), Pattern.CASE_INSENSITIVE);
        List<Bson> conditions = new ArrayList<>();
        for (String field : textFields) {
            conditions.add(Filters.regex(field, pattern));
        }
        if (text.matches("\\d{1,9}")) {
            conditions.add(Filters.eq("id", Integer.parseInt(text)));
        }
        return Filters.or(conditions);
    }
}
