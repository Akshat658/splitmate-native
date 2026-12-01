package com.splitmate.nativeapp
import org.json.JSONObject
import org.json.JSONArray
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

fun JSONObject.objects(k:String):List<JSONObject> = optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } } ?: emptyList()
fun JSONObject.amounts(k:String):Map<String,Long> = optJSONObject(k)?.let { o -> o.keys().asSequence().associateWith { o.getLong(it) } } ?: emptyMap()
fun JSONObject.paid():Map<String,Long> = amounts("payments").ifEmpty { mapOf(optString("payer") to optLong("amount")) }
fun JSONObject.id()=getString("id")
fun JSONObject.label()=optString("name", "Unknown")
fun JSONObject.memberName(id:String)=objects("members").find { it.id()==id }?.label() ?: "Former member"
fun JSONObject.activeMembers()=objects("members").filterNot{it.optBoolean("inactive")}
fun money(c:Long):String = NumberFormat.getCurrencyInstance(Locale("en","IN")).format(BigDecimal.valueOf(c,2))
fun paise(s:String):Long = BigDecimal(s.trim()).movePointRight(2).setScale(0,RoundingMode.UNNECESSARY).longValueExact()
fun rupees(n:Long)=BigDecimal.valueOf(n,2).toPlainString()
enum class SplitMode(val title:String){ Equal("Equal"), Exact("Exact"), Percent("Percent"), Shares("Shares"), Adjustment("Adjustment") }
fun allocate(total:Long, ids:List<String>, mode:SplitMode, values:Map<String,String>):Map<String,Long>{
 require(total in 1..100_000_000 && ids.isNotEmpty() && ids.distinct().size==ids.size){"Enter a valid amount and select members"}
 val v=ids.map { BigDecimal(values[it]?.ifBlank{"0"} ?: "0") }
 require(v.all{it>=BigDecimal.ZERO}){"Values cannot be negative"}
 val equal={n:Long -> ids.mapIndexed { i,id -> id to (n/ids.size+if(i<n%ids.size)1 else 0) }.toMap()}
 if(mode==SplitMode.Equal)return equal(total)
 if(mode==SplitMode.Exact||mode==SplitMode.Adjustment){
  val cents=v.map{it.movePointRight(2).longValueExact()}
  val left=total-cents.sum();require(left>=0 && (mode!=SplitMode.Exact||left==0L)){"Amounts must match the bill"}
  val extra=equal(left);return ids.mapIndexed { i,id -> id to (cents[i]+extra.getValue(id)) }.toMap()
 }
 val sum=v.fold(BigDecimal.ZERO,BigDecimal::add);require(sum>BigDecimal.ZERO && (mode!=SplitMode.Percent||sum.compareTo(BigDecimal("100"))==0)){"Percentages must total 100; shares must be positive"}
 val raw=v.map{it.multiply(BigDecimal(total)).divide(sum,24,RoundingMode.DOWN)}
 val floor=raw.map{it.longValueExactOrFloor()}.toMutableList()
 val order=raw.indices.sortedWith(compareByDescending<Int>{raw[it].subtract(BigDecimal(floor[it]))}.thenBy{it})
 repeat((total-floor.sum()).toInt()){floor[order[it%order.size]]++}
 return ids.mapIndexed { i,id -> id to floor[i] }.toMap()
}
private fun BigDecimal.longValueExactOrFloor()=setScale(0,RoundingMode.DOWN).longValueExact()
data class Transfer(val from:String,val to:String,val amount:Long)
fun balances(g:JSONObject):Map<String,Long>{
 val b=g.objects("members").associate{it.id() to 0L}.toMutableMap()
 fun add(id:String,n:Long){b[id]=(b[id]?:0)+n}
 for(e in g.objects("expenses")){e.paid().forEach{(id,n)->add(id,n)};e.amounts("shares").forEach{(id,n)->add(id,-n)}}
 for(s in g.objects("settlements")){add(s.getString("from"),s.getLong("amount"));add(s.getString("to"),-s.getLong("amount"))}
 return b
}
fun match(b:Map<String,Long>):List<Transfer>{
 val d=b.filterValues{it<0}.entries.sortedBy{it.value}.map{it.key to -it.value}.toMutableList()
 val c=b.filterValues{it>0}.entries.sortedByDescending{it.value}.map{it.key to it.value}.toMutableList()
 val out=mutableListOf<Transfer>();var i=0;var j=0
 while(i<d.size&&j<c.size){val (f,x)=d[i];val(t,y)=c[j];val n=minOf(x,y);out+=Transfer(f,t,n);d[i]=f to x-n;c[j]=t to y-n;if(x==n)i++;if(y==n)j++}
 return out
}
fun transfers(g:JSONObject):List<Transfer>{
 if(g.optBoolean("simplify",true))return match(balances(g))
 val p=linkedMapOf<Pair<String,String>,Long>()
 fun add(f:String,t:String,n:Long){val k=if(f<t)f to t else t to f;p[k]=(p[k]?:0)+if(f<t)n else -n}
 for(e in g.objects("expenses")){
  val b=g.objects("members").associate{it.id() to 0L}.toMutableMap()
  e.paid().forEach{(id,n)->b[id]=(b[id]?:0)+n};e.amounts("shares").forEach{(id,n)->b[id]=(b[id]?:0)-n}
  match(b).forEach{add(it.from,it.to,it.amount)}
 }
 g.objects("settlements").forEach{add(it.getString("to"),it.getString("from"),it.getLong("amount"))}
 return p.mapNotNull{(k,n)->if(n>0)Transfer(k.first,k.second,n) else if(n<0)Transfer(k.second,k.first,-n) else null}
}
