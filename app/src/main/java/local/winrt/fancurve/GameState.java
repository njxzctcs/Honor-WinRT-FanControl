package local.winrt.fancurve;

import java.util.Set;

// Keep only the currently resumed whitelist match. Never retain other app names.
final class GameState {
    private String match;
    void resume(String pkg,Set<String> selected){
        match=selected.contains(pkg)?pkg:null;
    }
    void pause(String pkg){
        if(pkg!=null && pkg.equals(match))match=null;
    }
    boolean active(Set<String> selected){return match!=null && selected.contains(match);}
    void clear(){match=null;}
}
