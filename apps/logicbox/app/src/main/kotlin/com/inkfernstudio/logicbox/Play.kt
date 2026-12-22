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
import androidx.compose.ui.platform.LocalView
import androidx.compose.animation.core.animateFloatAsState

@Composable fun PuzzlePage(s:Session,save:(Session)->Unit,done:()->Unit){
 val p=s.puzzle
 val k=p.kind
 val view=LocalView.current
 val latest by rememberUpdatedState(s)
 val update by rememberUpdatedState(save)
 var input by rememberSaveable{mutableIntStateOf(1)}
 var check by rememberSaveable{mutableStateOf(false)}
 var marked by rememberSaveable{mutableIntStateOf(-1)}
 var explain by rememberSaveable{mutableStateOf(false)}
 LaunchedEffect(s.complete){
    if(!s.complete)while(true){delay(1000);if(view.hasWindowFocus())update(latest.copy(seconds=latest.seconds+1))}
 }
 Header(names(R.array.types)[k.ordinal])
 val progress by animateFloatAsState(s.cells.count{it!=0}.toFloat()/s.cells.size,label="completion")
 LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth())
 if(s.complete){
    Header(str(R.string.solved))
    Text(str(R.string.track,s.seconds,s.misses))
    Big(R.string.next,done)
 }else{
    Rail{
       Small(R.string.undo){save(s.undo());check=false;marked=-1}
       Small(R.string.check){check=true;save(s.copy(misses=s.misses+s.errors))}
       Small(R.string.hint){marked=s.target();save(s.hint());check=false}
    }
    if(check)Text(str(R.string.wrong,s.errors))
    if(k.numbers)Rail{
       for(i in 1..p.max)FilterChip(i==input,{input=i},{Text(i.toString())},Modifier.sizeIn(minWidth=48.dp,minHeight=48.dp))
       Small(R.string.clear){input=0}
    }
 }
 BoardView(p,s.cells,marked){i->
    save(s.set(i,if(k.numbers)input else (s.cells[i]+1)%3))
    marked=i;check=false
 }
 if(!s.complete){
    Text(str(if(k.numbers)R.string.numguide else R.string.guide))
    Text(names(R.array.rules)[k.ordinal])
    Small(R.string.show){explain=!explain}
    if(explain)Text(names(R.array.tricks)[k.ordinal])
 }
}
