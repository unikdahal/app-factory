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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.*

val boards=listOf(0xff9b542e,0xff536169,0xffb95238,0xff98701b)
val pieces=listOf(0xfff6d494,0xffa4ecdd,0xffe3e4e9)
@Composable fun PitBoard(b:Board,enabled:Boolean=false,mark:Int?=null,wood:Int=0,seed:Int=0,tap:(Int)->Unit={}){
 val legal=b.legal()
 val size=with(LocalDensity.current){maxOf(52.dp,32.dp*fontScale)}
 val material=Color(boards[wood])
 @Composable fun pit(i:Int,side:Int,store:Boolean=false){
    val count=b.cups[i]
    val name=str(if(side==0)R.string.you else R.string.them)
    val label=if(store)str(R.string.store,name,count) else str(R.string.pit,name,i-b.row(side).first+1,count)
    val possible=enabled && i in legal
    val shape=RoundedCornerShape(46)
    Box(Modifier.width(size).height(if(store)size*2 else size)
       .then(if(possible) Modifier.clickable{tap(i)} else Modifier)
       .padding(2.dp).background(Color(0xff301d18),shape)
       .border(if(mark==i)4.dp else 2.dp,when{mark==i->Color(0xffffb029);possible->Color.White;else->Color(0x66492821)},shape)
       .semantics(mergeDescendants=true){contentDescription=label},contentAlignment=Alignment.Center){
       Canvas(Modifier.fillMaxSize()){
          repeat(minOf(count,18)){j->
             val a=j*2*PI/minOf(count,18)
             val p=Offset(center.x*(1+.65f*cos(a).toFloat()),center.y*(1+.65f*sin(a).toFloat()))
             drawCircle(Color(pieces[seed]),this.size.width*.062f,p)
          }
       }
       Text(count.toString(),color=Color.White,style=MaterialTheme.typography.titleMedium)
    }
 }
 Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.Center){
    Box(Modifier.background(Brush.verticalGradient(listOf(material,Color(0xff45251e),material)),RoundedCornerShape(24.dp)).padding(5.dp)){
       Row(verticalAlignment=Alignment.CenterVertically){
          pit(b.store(1),1,true)
          Column{
             Row{for(i in b.row(1).reversed())pit(i,1)}
             Row{for(i in b.row(0))pit(i,0)}
          }
          pit(b.store(0),0,true)
       }
    }
 }
}

@Composable fun Drops(b:Board,pit:Int,delayMs:Int,repeatMove:Boolean=false,finish:()->Unit={}){
 var frame by remember(b,pit){mutableStateOf(b)}
 var mark by remember(b,pit){mutableStateOf(pit)}
 val latest by rememberUpdatedState(finish)
 LaunchedEffect(b,pit){
    do{
       mark=pit
       frame=b
       delay(delayMs.toLong()*2)
       val p=b.cups.toMutableList()
       p[pit]=0
       for(i in b.trace(pit)){
          p[i]++
          mark=i
          frame=b.copy(cups=p.toList())
          delay(delayMs.toLong())
       }
       frame=b.play(pit)
       delay(if(repeatMove)1200L else 100L)
    }while(repeatMove)
    latest()
 }
 PitBoard(frame,mark=mark)
}
