package local.winrt.fancurve;

import java.util.*;

// Keep only the active page of each selected app. In multi-window several
// different packages can be resumed at once.
final class GameState {
    private static final class Page {
        final String name;
        final long resumed;
        long paused=-1;
        Page(String name,long time){ this.name=name; resumed=time; }
    }
    private final Map<String,Page> matches=new HashMap<>();
    void resume(String pkg,String page,long time,Set<String> selected){
        if(!selected.contains(pkg))return;
        Page current=matches.get(pkg);
        if(current==null || time>=current.resumed)matches.put(pkg,new Page(page,time));
    }
    void leave(String pkg,String page,long time,boolean stopped){
        Page current=matches.get(pkg);
        if(current==null || time<current.resumed)return;
        if(page!=null && current.name!=null && !page.equals(current.name))return;
        if(stopped)matches.remove(pkg);
        else current.paused=time;
    }
    boolean active(Set<String> selected,long now){
        Iterator<Map.Entry<String,Page>> it=matches.entrySet().iterator();
        while(it.hasNext()){
            Map.Entry<String,Page> e=it.next();
            long pause=e.getValue().paused;
            if(!selected.contains(e.getKey()) || (pause>=0 && now-pause>=8000L))it.remove();
        }
        return !matches.isEmpty();
    }
    void clear(){matches.clear();}
}
