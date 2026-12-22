package com.inkfernstudio.logicbox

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
import com.inkfernstudio.logicbox.logic.*
import androidx.compose.ui.res.stringArrayResource as names
import com.inkfernstudio.logicbox.logic.puzzles.*
import android.graphics.Paint
import android.graphics.Canvas as Sheet
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.Offset
import kotlin.math.*

fun Sheet.board(p:Puzzle,values:List<Int>,cell:Float,mark:Int=-1){
 val n=p.n
 val ink=0xff202949.toInt()
 val blue=0xff304bbc.toInt()
 val mint=0xffc2e8dc.toInt()
 val white=0xfffffdf6.toInt()
 val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{textAlign=Paint.Align.CENTER;strokeWidth=cell*.02f}
 fun label(text:String,x:Float,y:Float,color:Int=ink,scale:Float=.42f){
    pen.textSize=cell*scale
    pen.color=color
    drawText(text,x,y-(pen.ascent()+pen.descent())/2,pen)
 }
 save()
 translate(cell,cell)
 for(i in values.indices){
    val x=(i%n)*cell;val y=(i/n)*cell
    val cx=x+cell/2;val cy=y+cell/2
    val value=values[i]
    val block=p.walls[i]
    pen.color=when{
       i==mark->0xffffcf87.toInt()
       block>=0->ink
       p.fixed[i]!=0->mint
       else->white
    }
    drawRect(x,y,x+cell,y+cell,pen)
    if(block>=0){
       if(block==10){
          pen.color=mint
          drawCircle(cx,cy-.07f*cell,.23f*cell,pen)
          drawRect(cx-.035f*cell,cy,cx+.035f*cell,cy+.32f*cell,pen)
       }else if(block!=9)label(block.toString(),cx,cy,white)
    }else{
       if(value!=0){
          if(p.kind.numbers)label(value.toString(),cx,cy,if(p.fixed[i]!=0)ink else blue,.54f)
          else if(value==2)label("×",cx,cy)
          else label(when(p.kind){Kind.STARS->"★";Kind.TENTS->"▲";Kind.LIGHTS->"☀";else->"●"},cx,cy,blue,.53f)
       }
       if(p.fixed[i]!=0){pen.color=ink;drawCircle(x+cell*.13f,y+cell*.13f,cell*.045f,pen)}
    }
 }
 pen.color=ink
 for(i in 0..n){
    val thick=cell*.052f
    val thin=cell*.016f
    pen.strokeWidth=if(p.kind==Kind.SUDOKU && i%(n/2)==0)thick else thin
    drawLine(cell*i,0f,cell*i,n*cell,pen)
    pen.strokeWidth=if(p.kind==Kind.SUDOKU && i%2==0)thick else thin
    drawLine(0f,cell*i,n*cell,cell*i,pen)
 }
 for(j in 0 until 4*n){
    val clues=p.side[j]
    val a=(j%n+.5f)*cell
    val edge=if(j>=2*n)(n+.5f)*cell else -.5f*cell
    if(j/n%2==0){
       val text=clues.joinToString(" ")
       label(text,edge,a,ink,minOf(.4f,1.38f/maxOf(1,text.length)))
    }else clues.forEachIndexed{index,v->label(v.toString(),a,edge+(index-(clues.size-1)/2f)*cell*.32f,ink,if(clues.size>1).31f else .4f)}
 }
 restore()
}

@Composable fun BoardView(p:Puzzle,cells:List<Int>,mark:Int=-1,edit:Boolean=false,tap:(Int)->Unit){
 val n=p.n
 val minSize=48.dp*LocalDensity.current.fontScale.coerceAtLeast(1f)
 BoxWithConstraints(Modifier.fillMaxWidth()){
    val step=maxOf(minSize,minOf(78.dp,maxWidth/(n+2)))
    Box(Modifier.horizontalScroll(rememberScrollState())){
      Box(Modifier.size(step*(n+2)).background(Color(0xfffff5df))){
        Canvas(Modifier.fillMaxSize()){drawContext.canvas.nativeCanvas.board(p,cells,size.width/(n+2),mark)}
        for(i in cells.indices){
           val value=when{
              p.walls[i]==10->str(R.string.tree)
              p.walls[i]>=0->str(R.string.wall,p.walls[i])
              cells[i]==0->str(R.string.blank)
              p.kind.numbers->cells[i].toString()
              else->str(if(cells[i]==1)R.string.yes else R.string.no)
           }
           val description=str(R.string.cell,i/n+1,i%n+1,value)
           Box(Modifier.offset(step*(i%n+1),step*(i/n+1)).size(step)
             .then(if(p.walls[i]<0 && (edit || p.fixed[i]==0))Modifier.clickable{tap(i)} else Modifier)
             .semantics{contentDescription=description})
        }
      }
    }
 }
}
@Composable fun Mini(kind:Kind){
 val label=str(R.string.glyph,names(R.array.types)[kind.ordinal])
 Canvas(Modifier.size(56.dp).semantics{contentDescription=label}){
    val step=size.width/4
    repeat(16){i->
       val x=i%4*step
       val y=i/4*step
       val bit=(i*7+kind.ordinal*3+i/4*kind.ordinal)%11
       if(bit<5)drawCircle(Color(0xff4152a7),step*.39f,Offset(x+step/2,y+step/2))
       else drawRect(if(bit<8)Color(0xfff3af75)else Color(0xff7acdb5),Offset(x,y),androidx.compose.ui.geometry.Size(step*.87f,step*.87f))
    }
 }
}
