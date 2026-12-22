package com.inkfernstudio.mancala

import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource as str
import androidx.compose.ui.unit.dp
import dev.factory.ui.*
import kotlinx.coroutines.*
import com.inkfernstudio.mancala.logic.*
import androidx.compose.ui.res.stringArrayResource as names
@Composable fun Playing(m:Match,c:Club,settings:(Club)->Unit,move:(Match)->Unit,result:()->Unit,rules:()->Unit){
 val b=m.board
 var playing by remember{mutableStateOf<Pair<Board,Int>?>(null)}
 var paused by rememberSaveable{mutableStateOf(false)}
 var hint by remember(m.moves){mutableStateOf<Int?>(null)}
 var asking by remember(m.moves){mutableStateOf(false)}
 val currentMove by rememberUpdatedState(move)
 fun drop(i:Int){
    if(playing!=null || i !in b.legal())return
    playing=b to i
    currentMove(m.move(i))
 }
 val animation=playing
 LaunchedEffect(m.moves,animation,paused,asking){
    if(animation!=null)return@LaunchedEffect
    if(b.over){result();return@LaunchedEffect}
    if(!paused && (m.phone || asking)){
       delay(350)
       val pit=withTimeoutOrNull(2500){withContext(Dispatchers.Default){
          val worker=currentCoroutineContext()
          b.pick(if(m.phone)m.level else 4,m.seed*1000+m.moves.size){worker.ensureActive()}
       }}?:b.legal().first()
       if(m.phone)drop(pit) else {hint=pit;asking=false}
    }
 }
 val side=str(if(b.turn==0)R.string.you else if(m.solo)R.string.phone else R.string.them)
 Title(names(R.array.names)[b.rule.ordinal])
 Text(if(animation!=null)str(R.string.picked,animation.first.cups[animation.second])else str(R.string.turn,side))
 Text(str(R.string.score,b.score(0),b.score(1)),style=MaterialTheme.typography.headlineMedium)
 if(animation!=null)Drops(animation.first,animation.second,c.speed){playing=null}
 else PitBoard(b,!m.phone && !paused && !asking,hint){drop(it)}
 if(!b.over && animation==null){
   if(paused)Lead(R.string.again){paused=false}
   else if(m.phone || asking){
      Text(str(R.string.think))
      Option(R.string.cancel){paused=true;asking=false}
   }else{
      val choice=hint
      Text(if(choice==null)str(R.string.tap)else str(R.string.hinted,choice-b.row(b.turn).first+1))
      Option(R.string.hint){asking=true}
   }
 }
 val speeds=listOf(35,90,230)
 Text(str(R.string.speed))
 Select(R.array.speeds,speeds.indexOf(c.speed)){settings(c.copy(speed=speeds[it]))}
 Option(R.string.rules,rules)
}

@Composable fun RuleBook(c:Club,save:(Club)->Unit,play:()->Unit){
 Select(R.array.names,c.rule.ordinal){save(c.copy(rule=Rule.entries[it]))}
 Text(str(R.string.how))
 Text(names(R.array.guide)[c.rule.ordinal])
 if(c.match?.board?.over!=false)Lead(R.string.example,play) else Text(str(R.string.leave))
 Title(str(R.string.animate))
 val capture=Board(cups=listOf(1,0,1,0,0,0,0,1,0,0,0,4,0,0))
 listOf(R.string.sow,R.string.extra,R.string.take).forEachIndexed{i,id->
    Text(str(id))
    Drops(if(i==2)capture else Board(),if(i==1)2 else 0,320,true)
 }
}

@Composable fun Replay(m:Match){
 var index by rememberSaveable{mutableIntStateOf(0)}
 val b=remember(index){m.at(index)}
 Title(str(R.string.moves,index,m.moves.size))
 PitBoard(b,mark=m.moves.getOrNull(index))
 Text(str(R.string.score,b.score(0),b.score(1)))
 Line{
    if(index>0)Option(R.string.prev){index--}
    if(index<m.moves.size)Option(R.string.advance){index++}
 }
 if(m.moves.isNotEmpty())Slider(index.toFloat(),{index=it.toInt()},valueRange=0f..m.moves.size.toFloat())
}
