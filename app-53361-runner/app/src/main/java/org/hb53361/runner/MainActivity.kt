package org.hb53361.runner

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {

    private lateinit var logView: TextView
    private val workDir = File("/data/local/tmp/hb53361run")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        logView = findViewById(R.id.logView)
        findViewById<Button>(R.id.btnCheck).setOnClickListener { runBg { doCheck() } }
        findViewById<Button>(R.id.btnStage).setOnClickListener { runBg { doStage() } }
        findViewById<Button>(R.id.btnRun).setOnClickListener { runBg { doRun() } }
        log("53361 runner就绪。先点 预检，再 落盘，最后 运行。\n")
    }

    private fun runBg(f: () -> Unit) {
        Thread {
            try {
                f()
            } catch (e: Exception) {
                log("异常: " + e.message + "\n")
            }
        }.start()
    }

    private fun log(s: String) {
        runOnUiThread {
            logView.append(s)
            val l = logView.layout
            if (l != null) {
                val y = l.getLineTop(logView.lineCount) - logView.height
                if (y > 0) logView.scrollTo(0, y)
            }
        }
    }

    private fun sh(cmd: String): Pair<Int, String> {
        val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
        val out = p.inputStream.bufferedReader().readText() +
                p.errorStream.bufferedReader().readText()
        return Pair(p.waitFor(), out)
    }

    private fun doCheck() {
        log("== 预检 ==\n")
        val uname = sh("uname -r")
        log("内核: " + uname.second.trim() + " (rc=" + uname.first + ")\n")
        val uhid = sh("ls -l /dev/uhid 2>&1; ls /dev/input/event* 2>&1 | head -3")
        log("uhid/evdev:\n" + uhid.second + "\n")
        val enf = sh("cat /sys/fs/selinux/enforce 2>&1")
        log("enforce: " + enf.second.trim() + "\n")
        val eng = File("/data/local/tmp/cve53361")
        if (eng.exists()) {
            log("engine: /data/local/tmp/cve53361 " + eng.length() + "B\n")
        } else {
            log("engine 缺失：先把诊断包 hb210-gfde-probe.zip 里的 cve53361 拷到 /data/local/tmp/ 并 chmod 755\n")
        }
    }

    private fun doStage() {
        log("== 落盘 ==\n")
        workDir.mkdirs()
        var n = 0
        val names = arrayOf("run.sh", "cve53361.profile")
        for (i in names.indices) {
            assets.open(names[i]).use { ins ->
                File(workDir, names[i]).outputStream().use { ins.copyTo(it) }
            }
            n++
        }
        sh("chmod 755 " + workDir.absolutePath + "/run.sh")
        log("已落盘" + n + "个文件到" + workDir.absolutePath + "/\n")
    }

    private fun doRun() {
        log("== 运行（可能耗时，勿切后台） ==\n")
        val env = arrayOf(
            "HB53361_ENGINE=/data/local/tmp/cve53361",
            "CVE53361_PROFILE=" + workDir.absolutePath + "/cve53361.profile"
        )
        val p = Runtime.getRuntime().exec(
            arrayOf("sh", workDir.absolutePath + "/run.sh"), env
        )
        p.inputStream.bufferedReader().forEachLine { line -> log(line + "\n") }
        val err = p.errorStream.bufferedReader().readText()
        if (err.isNotEmpty()) log("[stderr]\n" + err + "\n")
        val rc = p.waitFor()
        log("== 结束 rc=" + rc + "（把整屏日志发回分析） ==\n")
    }
}
