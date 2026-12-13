package dev.blunt.cli;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Tokenizer {
    private static Pattern pattern = Pattern.compile("\"([^\"]*)\"|'([^']*)'|(\\S+)");

    public static List<String> tokenize(String command) {
        List<String> list = new ArrayList<>();
        Matcher m = pattern.matcher(command);

        while (m.find()) {
            if (m.group(1) != null) {
                if (!m.group(1).isBlank() || !m.group(1).isEmpty())
                    list.add(m.group(1));
            }
            else if(m.group(2) != null){
                if(!m.group(2).isBlank() || !m.group(2).isEmpty()){
                    list.add(m.group(2));
                }
            } 
            else {
                if (!m.group(3).isBlank() || !m.group(3).isEmpty())
                    list.add(m.group(3));
            }
        }

        return list;
    }

}
