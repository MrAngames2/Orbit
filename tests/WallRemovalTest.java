package dev.orbit.home;
import java.util.*;
public class WallRemovalTest {
 public static void main(String[] args){
  List<String> all=new ArrayList<>(Arrays.asList("copy","broken","dots/1","dots/2","dots/3"));
  List<String> hidden=new ArrayList<>();
  Set<String> batch=new HashSet<>(Arrays.asList("copy","broken","dots/1","dots/3"));
  String active=WallRemoval.apply(all,batch,"dots/1",hidden,k->k.equals("copy"));
  assert active.equals("dots/2") && hidden.equals(Arrays.asList("dots/1","dots/3"));
  assert batch.equals(Collections.singleton("broken"));
  all.retainAll(Arrays.asList("broken","dots/2"));
  batch.clear();batch.add(active);
  active=WallRemoval.apply(all,batch,active,hidden,k->false);
  assert active.equals("broken") && batch.isEmpty();
  batch.add(active);
  try{WallRemoval.apply(Collections.singletonList(active),batch,active,hidden,k->{throw new AssertionError();});throw new AssertionError();}
  catch(IllegalArgumentException expected){}
  System.out.println("PASS");
 }
}
