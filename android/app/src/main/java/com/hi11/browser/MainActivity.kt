package com.hi11.browser

import android.app.*
import android.content.*
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.*
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var address: EditText
    private lateinit var web: WebView
    private val io = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("hi11", MODE_PRIVATE) }
    private val bookmarks = linkedSetOf<String>()
    private var token: String? = null

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        bookmarks.addAll(prefs.getStringSet("bookmarks", emptySet()) ?: emptySet())
        token = prefs.getString("token", null)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(5,5,5,0) }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        address = EditText(this).apply {
            hint = "Search or enter address"; singleLine = true; textSize = 14f
            imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, action, _ -> if(action == EditorInfo.IME_ACTION_GO){ go(text.toString()); true } else false }
        }
        bar.addView(address, LinearLayout.LayoutParams(0,48,1f))
        bar.addView(btn("Go"){ go(address.text.toString()) })
        root.addView(bar)
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(btn("Back"){ if(web.canGoBack()) web.goBack() })
        actions.addView(btn("Forward"){ if(web.canGoForward()) web.goForward() })
        actions.addView(btn("Reload"){ web.reload() })
        actions.addView(btn("Bookmark"){ toggleBookmark() })
        actions.addView(btn("Saved"){ showBookmarks() })
        actions.addView(btn("Account"){ accountDialog() })
        root.addView(actions)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.loadsImagesAutomatically = true
        web.settings.useWideViewPort = true
        web.settings.loadWithOverviewMode = true
        web.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView, url: String) { address.setText(url) }
        }
        web.webChromeClient = WebChromeClient()
        web.setDownloadListener { url, agent, disposition, mime, _ ->
            try {
                val name = URLUtil.guessFileName(url, disposition, mime)
                val req = DownloadManager.Request(Uri.parse(url)).setMimeType(mime)
                    .addRequestHeader("User-Agent", agent)
                    .addRequestHeader("Cookie", CookieManager.getInstance().getCookie(url) ?: "")
                    .setTitle(name).setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
                (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(req)
                toast("Download started")
            } catch (_: Exception) { toast("Download failed") }
        }
        root.addView(web, LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
        web.loadUrl("https://www.google.com")
    }

    private fun btn(label:String, action:()->Unit) = Button(this).apply {
        text=label; textSize=10f; isAllCaps=false; setPadding(3,0,3,0); setOnClickListener{action()}
    }
    private fun go(input:String) {
        val q=input.trim()
        if(q.isEmpty()) return
        val target=when {
            q.startsWith("https://") || q.startsWith("http://") -> q
            q.contains(".") && !q.contains(" ") -> "https://"+q
            else -> "https://www.google.com/search?q="+URLEncoder.encode(q,"UTF-8")
        }
        web.loadUrl(target)
    }
    private fun toggleBookmark() {
        val url=web.url ?: return
        if(!bookmarks.add(url)) bookmarks.remove(url)
        prefs.edit().putStringSet("bookmarks",bookmarks.toSet()).apply()
        toast(if(bookmarks.contains(url)) "Bookmark saved" else "Bookmark removed")
        sync()
    }
    private fun showBookmarks() {
        val list=bookmarks.toList()
        AlertDialog.Builder(this).setTitle("Bookmarks").setItems(list.toTypedArray()){_,i->web.loadUrl(list[i])}
            .setPositiveButton("Close",null).show()
    }
    private fun accountDialog() {
        val box=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(24,4,24,0)}
        val email=EditText(this).apply{hint="Email";inputType=33}
        val pass=EditText(this).apply{hint="Password (10+ characters)";inputType=129}
        box.addView(email);box.addView(pass)
        AlertDialog.Builder(this).setTitle("Hi11 Cloud Sync").setView(box)
            .setPositiveButton("Sign in"){_,_->auth(email.text.toString(),pass.text.toString(),false)}
            .setNeutralButton("Create account"){_,_->auth(email.text.toString(),pass.text.toString(),true)}
            .setNegativeButton("Bookmarks"){_,_->showBookmarks()}.show()
    }
    private fun auth(email:String,password:String,register:Boolean) {
        io.execute { try {
            val result=api(if(register) "/api/auth/register" else "/api/auth/login","POST",
                JSONObject().put("email",email.trim()).put("password",password))
            token=result.getString("accessToken");prefs.edit().putString("token",token).apply()
            val cloud=api("/api/sync","GET",null,token!!).optJSONObject("data")?.optJSONArray("bookmarks")
            if(cloud!=null) for(i in 0 until cloud.length()) bookmarks.add(cloud.getString(i))
            prefs.edit().putStringSet("bookmarks",bookmarks.toSet()).apply()
            runOnUiThread{toast("Signed in; bookmarks synced")}
        } catch(e:Exception){runOnUiThread{toast("Account error: "+(e.message ?: "network"))}} }
    }
    private fun sync() {
        val t=token ?: return
        val list=org.json.JSONArray();bookmarks.forEach{list.put(it)}
        io.execute{try{api("/api/sync","PUT",JSONObject().put("data",JSONObject().put("bookmarks",list)),t)}
            catch(e:Exception){runOnUiThread{toast("Sync failed")}}}
    }
    private fun api(path:String,method:String,body:JSONObject?,bearer:String?=null):JSONObject {
        val c=URL(BuildConfig.API_BASE_URL.trimEnd('/')+path).openConnection() as HttpURLConnection
        c.requestMethod=method;c.connectTimeout=12000;c.readTimeout=12000
        c.setRequestProperty("Accept","application/json")
        bearer?.let{c.setRequestProperty("Authorization","Bearer "+it)}
        if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(body.toString().toByteArray())}}
        val code=c.responseCode;val stream=if(code in 200..299)c.inputStream else c.errorStream
        val result=JSONObject(stream.bufferedReader().use{it.readText()});c.disconnect()
        if(code !in 200..299) throw IllegalStateException(result.optString("error","HTTP "+code))
        return result
    }
    private fun toast(s:String)=Toast.makeText(this,s,Toast.LENGTH_SHORT).show()
    @Deprecated("Deprecated in Android")
    override fun onBackPressed(){if(web.canGoBack())web.goBack() else super.onBackPressed()}
    override fun onDestroy(){web.destroy();io.shutdown();super.onDestroy()}
}
