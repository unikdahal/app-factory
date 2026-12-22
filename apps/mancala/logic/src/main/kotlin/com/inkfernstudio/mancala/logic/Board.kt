package com.inkfernstudio.mancala.logic

import kotlinx.serialization.Serializable
import kotlin.random.Random
import com.inkfernstudio.mancala.logic.boardgames.choose

enum class Rule(val n:Int=6,val seeds:Int=4,val oware:Boolean=false){
 KALAH,OWARE(oware=true)
}

@Serializable data class Board(val rule:Rule=Rule.KALAH,
 val cups:List<Int> = List(2*(rule.n+1)){if((it+1)%(rule.n+1)==0)0 else rule.seeds},
 val turn:Int=0,val quiet:Int=0){
 init{require(turn in 0..1 && cups.size==2*(rule.n+1) && cups.all{it in 0..128} && cups.sum()<=128)}
 fun store(side:Int)=(side+1)*(rule.n+1)-1
 fun row(side:Int)=store(side)-rule.n until store(side)
 fun score(side:Int)=cups[store(side)]
 fun held(side:Int)=row(side).sumOf{cups[it]}
 val winner get()=when{score(0)>score(1)->0;score(1)>score(0)->1;else->-1}
 fun trace(pit:Int):List<Int>{
   var i=pit
   return List(cups[pit]){
      do{i=(i+1)%cups.size}while(i==store(1-turn) || rule.oware && (i==pit || i==store(turn)))
      i
   }
 }
 fun legal():List<Int>{
   if(quiet>=80)return emptyList()
   val empty=held(1-turn)==0
   if(!rule.oware && empty)return emptyList()
   if(rule.oware && (score(0)>24 || score(1)>24 || score(0)==24 && score(1)==24))return emptyList()
   return row(turn).filter{cups[it]>0 && (!empty || trace(it).any{j->j in row(1-turn)})}
 }
 val over get()=legal().isEmpty()
 fun play(pit:Int):Board{
   require(pit in legal())
   val p=cups.toMutableList()
   p[pit]=0
   val path=trace(pit)
   path.forEach{p[it]++}
   val last=path.last()
   val home=store(turn)
   val opposite=2*rule.n-last
   if(rule.oware){
      val harvest=(last downTo row(1-turn).first).takeWhile{it in row(1-turn) && p[it] in 2..3}
      if(row(1-turn).any{it !in harvest && p[it]>0})harvest.forEach{p[home]+=p[it];p[it]=0}
   }else if(last in row(turn) && p[last]==1 && p[opposite]>0){
      p[home]+=1+p[opposite];p[last]=0;p[opposite]=0
   }
   val next=copy(cups=p,turn=if(last==home)turn else 1-turn,quiet=if(p[home]==score(turn))quiet+1 else 0)
   if(!next.over)return next
   val swept=p.toMutableList()
   for(side in 0..1)for(i in row(side)){swept[store(side)]+=p[i];swept[i]=0}
   return next.copy(cups=swept)
 }
}

fun Board.pick(level:Int,seed:Long,check:()->Unit={}):Int{
 val random=Random(seed)
 require(level in 0..4)
 if(level==0 || level==1 && random.nextInt(100)<55)return legal().random(random)
 return choose(this,listOf(0,1,1,3,5)[level],3500,seed,Board::legal,Board::play,{it.turn==turn},{b->
    val diff=b.score(turn)-b.score(1-turn)
    if(b.over)diff*200 else diff*16+(if(b.turn==turn)5 else -5)+b.held(turn)-b.held(1-turn)
 },check)
}
