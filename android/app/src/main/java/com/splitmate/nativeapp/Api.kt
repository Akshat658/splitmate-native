package com.splitmate.nativeapp
import android.app.Application
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private class Vault(app:Application){
 private val prefs=app.getSharedPreferences("session",0)
 private fun key():SecretKey{
  val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
  (ks.getKey("splitmate-session",null) as? SecretKey)?.let{return it}
  return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
   init(KeyGenParameterSpec.Builder("splitmate-session",KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
  }.generateKey()
 }
 fun save(s:JSONObject){
  val c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key())
  val bytes=c.doFinal(s.toString().toByteArray(Charsets.UTF_8))
  prefs.edit().putString("token",Base64.encodeToString(c.iv+bytes,Base64.NO_WRAP)).commit()
 }
 fun read():JSONObject?=runCatching{
  val b=Base64.decode(prefs.getString("token",null)?:return null,Base64.NO_WRAP)
  val c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,b.copyOfRange(0,12)))
  JSONObject(String(c.doFinal(b.copyOfRange(12,b.size)),Charsets.UTF_8))
 }.getOrNull()
 fun clear(){prefs.edit().clear().commit()}
}
private class HttpError(val status:Int,message:String):Exception(message)
class Api(app:Application){
 private val vault=Vault(app);private val lock=Mutex();private var session=vault.read()
 fun hasSession()=session!=null
 private fun http(url:String,method:String,body:JSONObject?,token:String?,auth:Boolean):JSONObject{
  val c=URL(url).openConnection() as HttpURLConnection
  try{
   c.requestMethod=method;c.connectTimeout=20000;c.readTimeout=85000;c.instanceFollowRedirects=false
   c.setRequestProperty("Accept","application/json")
   if(auth)c.setRequestProperty("apikey",BuildConfig.SUPABASE_KEY)
   if(token!=null)c.setRequestProperty("Authorization","Bearer $token")
   if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(body.toString().toByteArray(Charsets.UTF_8))}}
   val status=c.responseCode
   val raw=(if(status in 200..299)c.inputStream else c.errorStream)?.bufferedReader()?.use{it.readText()} ?: ""
   val json=runCatching{JSONObject(raw)}.getOrDefault(JSONObject())
   if(status !in 200..299)throw HttpError(status,json.optString("detail",json.optString("msg",json.optString("error_description","Request failed ($status)"))))
   return json
  }finally{c.disconnect()}
 }
 private fun store(s:JSONObject){session=s;vault.save(s)}
 suspend fun login(email:String,password:String)=withContext(Dispatchers.IO){lock.withLock{
  store(http(BuildConfig.SUPABASE_URL+"/auth/v1/token?grant_type=password","POST",JSONObject().put("email",email.trim()).put("password",password),null,true))
 }}
 private fun refresh(){
  val r=session?.optString("refresh_token") ?: throw HttpError(401,"Sign in again")
  try{store(http(BuildConfig.SUPABASE_URL+"/auth/v1/token?grant_type=refresh_token","POST",JSONObject().put("refresh_token",r),null,true))}
  catch(e:HttpError){if(e.status in 400..401){session=null;vault.clear()};throw e}
 }
 private fun token()=session?.optString("access_token")?:throw HttpError(401,"Sign in again")
 suspend fun call(path:String,method:String="GET",body:JSONObject?=null,auth:Boolean=false):JSONObject=withContext(Dispatchers.IO){lock.withLock{
  val url=(if(auth)BuildConfig.SUPABASE_URL else BuildConfig.API_URL)+path
  try{http(url,method,body,token(),auth)}catch(e:HttpError){if(e.status!=401)throw e;refresh();http(url,method,body,token(),auth)}
 }}
 suspend fun logout()=withContext(Dispatchers.IO){lock.withLock{try{session?.let{http(BuildConfig.SUPABASE_URL+"/auth/v1/logout","POST",null,token(),true)}}catch(_:Exception){}finally{session=null;vault.clear()}}}
}
class AppModel(app:Application):AndroidViewModel(app){
 private val api=Api(app)
 var signedIn by mutableStateOf(api.hasSession());private set
 var data by mutableStateOf<JSONObject?>(null);private set
 var busy by mutableStateOf(false);private set
 var error by mutableStateOf<String?>(null);private set
 var notice by mutableStateOf<String?>(null);private set
 val groups get()=data?.objects("groups")?:emptyList()
 val user get()=data?.optJSONObject("user")?:JSONObject()
 init{if(signedIn)refresh()}
 private fun work(block:suspend ()->Unit){if(busy)return;busy=true;error=null;viewModelScope.launch{try{block()}catch(e:Exception){if(e is CancellationException)throw e;error=e.message?:"Unable to connect";if(!api.hasSession()){signedIn=false;data=null}}finally{busy=false}}}
 private suspend fun load(){data=api.call("/api/bootstrap")}
 fun login(email:String,pw:String)=work{api.login(email,pw);signedIn=true;load()}
 fun refresh()=work{load()}
 fun mutate(path:String,method:String="POST",body:JSONObject?=null,onDone:()->Unit={})=work{api.call(path,method,body);onDone();notice="Saved";load()}
 fun account(body:JSONObject)=work{api.call("/auth/v1/user","PUT",body,true);load();notice="Account updated"}
 fun logout()=work{api.logout();signedIn=false;data=null}
 fun dismissError(){error=null}
 fun dismissNotice(){notice=null}
}
