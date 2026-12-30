package dev.orbit.home;

import java.util.*;
import java.util.function.Predicate;

final class WallRemoval {
 static String apply(List<String> all, Set<String> selected, String current,
                     List<String> hidden, Predicate<String> deleteCopy) {
  if(all.isEmpty() || selected.containsAll(all)) throw new IllegalArgumentException();
  int index=Math.max(0,all.indexOf(current));
  Set<String> removed=new HashSet<>();
  for(String key:all){
   if(!selected.contains(key))continue;
   if(key.startsWith("dots/"))hidden.add(key);
   else if(!deleteCopy.test(key))continue;
   removed.add(key);
  }
  selected.removeAll(removed);
  while(removed.contains(all.get(index)))index=(index+1)%all.size();
  return all.get(index);
 }
}
