package com.inkfernstudio.mancala.logic
import kotlinx.serialization.Serializable

@Serializable data class Match(val start:Board=Board(),val board:Board=start,val moves:List<Int> = emptyList(),
 val solo:Boolean=true,val level:Int=2,val seed:Long=1,val recorded:Boolean=false){
 fun move(i:Int)=copy(board=board.play(i),moves=moves+i)
 fun at(n:Int)=moves.take(n).fold(start,Board::play)
 val phone get()=solo && board.turn==1
}
@Serializable data class Club(val version:Int=1,val stack:List<String> = listOf("Home"),
 val match:Match?=null,val wins:Map<String,Int> = emptyMap(),
 val rule:Rule=Rule.KALAH,val strength:Int=2,val speed:Int=90,val serial:Long=1){
 fun finish(m:Match):Club{
    if(!m.board.over || m.recorded)return copy(match=m)
    val key=m.start.rule.name+m.level
    val won=m.solo && m.board.winner==0
    return copy(match=m.copy(recorded=true),wins=if(won)wins+(key to (wins.getOrDefault(key,0)+1)) else wins)
 }
}
