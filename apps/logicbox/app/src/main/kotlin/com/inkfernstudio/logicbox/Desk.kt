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
import java.time.LocalDate
import dev.factory.core.JsonStore

sealed class Screen(val key:String,val title:Int){
 object Today:Screen("Today",R.string.today)
 object Types:Screen("Types",R.string.types)
 object Lesson:Screen("Lesson",R.string.lesson)
 object Play:Screen("Play",R.string.play)
 object Saved:Screen("Saved",R.string.saved)
 companion object{val all=listOf(Today,Types,Lesson,Play,Saved)}
}
@Composable fun Big(id:Int,click:()->Unit)=Button(onClick=click,modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)){Text(str(id))}
@Composable fun Small(id:Int,click:()->Unit)=OutlinedButton(onClick=click,modifier=Modifier.heightIn(min=48.dp)){Text(str(id))}
@Composable fun Rail(content:@Composable RowScope.()->Unit)=Row(Modifier.horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp),content=content)
@Composable fun Header(text:String)=Text(text,style=MaterialTheme.typography.headlineSmall,color=MaterialTheme.colorScheme.primary)
@Composable fun Tile(kind:Kind,caption:String,solved:Boolean=false,open:()->Unit){
 Card(onClick=open,modifier=Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=if(solved)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant)){
    Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(16.dp)){
       Mini(kind)
       Column{
          Text(names(R.array.types)[kind.ordinal],style=MaterialTheme.typography.titleLarge)
          Text(if(solved)str(R.string.solved)else caption)
       }
    }
 }
}
data class Request(val id:String,val kind:Kind,val n:Int,val level:Int,val seed:Long)
fun dayRequest(day:Long,k:Kind)=Request("D$day-${k.name}",k,4,1,day*31+k.ordinal)
fun lessonRequest(k:Kind,i:Int)=Request("L${k.name}$i",k,4,i,110L+i)

@Composable fun Desk(store:JsonStore<Journal>){
 val ctx=LocalContext.current
 val db=remember{Archive(ctx)}
 DisposableEffect(db){onDispose{db.close()}}
 val activity=LocalActivity.current
 val initial=remember{runCatching{store.load()}}
 if(initial.getOrNull()?.version!=1){Text(str(R.string.error),Modifier.systemBarsPadding());return}
 var j by remember{mutableStateOf(initial.getOrThrow())}
 var active by remember{mutableStateOf<Session?>(null)}
 var error by remember{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 var job by remember{mutableStateOf<Job?>(null)}
 val page=Screen.all.find{it.key==j.stack.lastOrNull()}?:Screen.Today
 val day=LocalDate.now().toEpochDay()
 fun save(next:Journal){
    j=next
    runCatching{store.save(next)}.onFailure{error=true}
 }
 fun go(s:Screen,next:Journal=j){save(next.copy(stack=next.stack.takeWhile{it!=s.key}+s.key))}
 fun back(){save(j.copy(stack=j.stack.dropLast(1)))}
 fun keep(id:String,s:Session){
    active=s
    runCatching{db.save(id,s)}.onFailure{error=true}
 }
 fun open(r:Request){
    job=scope.launch{
       try{
          val session=withTimeout(10000){withContext(Dispatchers.Default){
             val worker=currentCoroutineContext()
             db.load(r.id)?:run{
                val p=generate(r.kind,r.n,r.level,r.seed){worker.ensureActive()}
                val proof=solve(p){worker.ensureActive()}
                check(proof.count==1)
                Session(p,proof.answer)
             }
          }}
          keep(r.id,session)
          go(Screen.Play,j.visit(day).copy(current=r.id,learned=j.learned+session.puzzle.kind))
       }catch(e:TimeoutCancellationException){error=true}
       catch(e:CancellationException){throw e}
       catch(e:Exception){error=true}
       finally{job=null}
    }
 }
 fun newGame(){
   val seed=j.serial+1
   save(j.copy(serial=seed))
   open(Request("N$seed",j.kind,j.n,j.level,seed))
 }
 LaunchedEffect(page){
    if(page==Screen.Play && active==null)open(Request(j.current,j.kind,j.n,j.level,j.serial))
 }
 BackHandler(page!=Screen.Today){back()}
 AppFrame(str(page.title),str(R.string.privacy_url),""){padding->
    key(page,j.current){
       Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
          if(page!=Screen.Today)Rail{
             TextButton(onClick={back()}){Text(str(R.string.back))}
             TextButton(onClick={go(Screen.Today)}){Text(str(R.string.today))}
          }
          when(page){
             Screen.Today->{
                val requests=daily(day).map{dayRequest(day,it)}
                val flags=remember(day,page){requests.map{db.solved(it.id)}}
                Header(str(R.string.daily))
                Text(str(R.string.label,str(R.string.done,flags.count{it}),str(R.string.days,j.days.size)))
                Rail{
                   Small(R.string.types){go(Screen.Types)}
                   Small(R.string.saved){go(Screen.Saved)}
                }
                if(j.current.isNotBlank() && !db.solved(j.current))Big(R.string.resume){open(Request(j.current,j.kind,j.n,j.level,j.serial))}
                requests.forEachIndexed{i,r->
                   Tile(r.kind,str(R.string.dimensions,r.n,r.n),flags[i]){open(r)}
                }
             }
             Screen.Types->Kind.entries.forEach{k->
                Tile(k,str(if(k in j.learned)R.string.lesson else R.string.learn)){go(Screen.Lesson,j.copy(kind=k,n=4))}
             }
             Screen.Lesson->{
                Lesson(j,db,{save(it)},{open(it)},{newGame()})
             }
             Screen.Saved->{
                val recent=remember{db.recent()}
                if(recent.isEmpty())Text(str(R.string.empty))
                recent.forEach{(id,type,seconds)->
                   val k=Kind.valueOf(type)
                   Tile(k,str(R.string.time,seconds)){open(Request(id,k,4,0,1))}
                }
             }
             Screen.Play->active?.let{s->
                PuzzlePage(s,{keep(j.current,it)}){
                   if(!s.acknowledged){keep(j.current,s.copy(acknowledged=true));if(activity!=null)Ads.onTaskFinished(activity)}
                   back()
                }
             }
          }
          Spacer(Modifier.height(12.dp))
       }
    }
 }
 if(job!=null)AlertDialog(onDismissRequest={job?.cancel()},text={Text(str(R.string.busy))},confirmButton={Small(R.string.cancel){job?.cancel()}})
 if(error)AlertDialog(onDismissRequest={error=false},text={Text(str(R.string.error))},confirmButton={Small(R.string.dismiss){error=false}})
}

@Composable fun Lesson(j:Journal,db:Archive,save:(Journal)->Unit,open:(Request)->Unit,start:()->Unit){
 val k=j.kind
 Header(names(R.array.types)[k.ordinal])
 Text(names(R.array.rules)[k.ordinal])
 Text(names(R.array.tricks)[k.ordinal])
 Text(str(R.string.tip))
 repeat(3){i->
    val r=lessonRequest(k,i)
    Tile(k,str(R.string.practice,i+1),db.solved(r.id)){open(r)}
 }
 Settings(j,save)
 Big(R.string.start,start)
}

@Composable fun Settings(j:Journal,save:(Journal)->Unit){
 Text(str(R.string.size))
 Rail{j.kind.sizes.forEach{n->FilterChip(j.n==n,{save(j.copy(n=n))},{Text(str(R.string.dimensions,n,n))})}}
 Text(str(R.string.level))
 Rail{names(R.array.levels).forEachIndexed{i,name->FilterChip(j.level==i,{save(j.copy(level=i))},{Text(name)})}}
}
