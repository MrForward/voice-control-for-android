package dev.voiceflow.local;

import java.util.Arrays;

/** A provider may suggest text. Only the user can put it into an editable field. */
public final class AiSuggestion {
    static final String HOME = "You are an Android command translator. Reply with exactly one line, no markdown. "
        + "For a requested caption write CAPTION: followed by the finished caption. "
        + "For an action reply COMMAND: followed by one English command from this grammar: "
        + "open APPNAME, search for QUERY, timer N seconds, take a selfie, choose a photo, "
        + "add glasses, add moustache, grayscale, original, review. "
        + "You may combine photo source then effect then review with 'then'. "
        + "For anything else or an ambiguous request reply ANSWER: followed by a brief answer or question. "
        + "No screen, history or device information is available. Never claim to have done anything.";
    static final String SCREEN = "Translate the user's request into one English screen navigation command. "
        + "Reply COMMAND: followed by exactly scroll up, scroll down, go back, show controls or find LABEL. "
        + "No screen or history is available. For anything else reply ANSWER: with a short explanation. "
        + "Never claim to have performed an action.";
    public final String kind, text;
    private AiSuggestion(String kind,String text){this.kind=kind;this.text=text;}

    public static AiSuggestion parse(String response,boolean screen){
        if(response==null || response.length()>4096)return null;
        int split=response.indexOf(':');
        if(split<1)return null;
        String type=response.substring(0,split).trim(), value=response.substring(split+1).trim();
        if(value.isEmpty() || value.matches("(?s).*[\\p{Cf}&&[^\\u200c\\u200d]].*"))return null;
        if(type.equals("ANSWER"))return new AiSuggestion("answer",value);
        if(!screen && type.equals("CAPTION"))return new AiSuggestion("caption",value);
        if(!type.equals("COMMAND") || value.length()>300 || value.matches("(?s).*[\\p{Cc}\\p{Zl}\\p{Zp}].*"))return null;
        boolean allowed;
        if(screen){
            allowed=Arrays.asList("down","up","back","list","find").contains(ScreenCommand.parse(value).action);
        }else{
            allowed=Arrays.asList("open","search","timer","selfie","pick","effect","share")
                .contains(Command.parse(value).action) || PhotoPlan.parse(value)!=null;
        }
        return allowed?new AiSuggestion("command",value):null;
    }
}
