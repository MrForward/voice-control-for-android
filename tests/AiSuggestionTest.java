package dev.voiceflow.local;
public final class AiSuggestionTest {
    private static int checks;
    private static void check(String line,boolean screen,String expected){
        AiSuggestion s=AiSuggestion.parse(line,screen);
        if(!(s==null?"blocked":s.kind).equals(expected))throw new AssertionError(line);
        checks++;
    }
    public static void main(String[] args){
        for(String line:new String[]{"timer 5 minutes","open Maps","choose a photo then grayscale then review",
                "search for Bengaluru", "add glasses"})check("COMMAND: "+line,false,"command");
        for(String line:new String[]{"scroll down","go back","find Home","show controls"})
            check("COMMAND: "+line,true,"command");
        for(boolean screen:new boolean[]{false,true}){
            for(String bad:new String[]{null,"","COMMAND:","delete all","COMMAND: run private",
                "COMMAND: save as friend","COMMAND: stop","COMMAND: delete all",
                "COMMAND: open Maps\nCOMMAND: go back","COMMAND: scroll down and go back",
                "COMMAND: open Maps\u202e","COMMAND: open Maps\u0001X","COMMAND: "+ "a".repeat(301)})
                check(bad,screen,"blocked");
            check("ANSWER: open Maps",screen,"answer");
        }
        check("CAPTION: Test",true,"blocked");
        check("CAPTION: What a team",false,"caption");
        check("COMMAND: scroll down",false,"blocked");
        check("COMMAND: timer 5 minutes",true,"blocked");
        System.out.println(checks+" AI response checks passed.");
    }
}
