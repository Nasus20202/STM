package dev.nasuta.stm.lab2

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : AppCompatActivity() {
    private lateinit var layout: ConstraintLayout
    private lateinit var menu: LinearLayout
    private lateinit var backButton: Button

    private var drawView: DrawView? = null
    private var server: Server? = null
    private var client: Client? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        layout = findViewById(R.id.mainView)
        menu = findViewById(R.id.menu)
        backButton = findViewById(R.id.backButton)
        val ipEdit = findViewById<EditText>(R.id.ipEdit)

        findViewById<TextView>(R.id.myIpText).text = "My IP: ${getMyIp()}"

        // Task 1: start the server thread
        findViewById<Button>(R.id.serverButton).setOnClickListener {
            val drawView = DrawView(this, isServer = true)
            showGame(drawView)

            server = Server(drawView)
            server!!.start()
        }

        // Task 1: start the client thread with the server IP entered by the user
        findViewById<Button>(R.id.clientButton).setOnClickListener {
            val drawView = DrawView(this, isServer = false)
            showGame(drawView)

            client = Client(drawView)
            client!!.dstAddress = ipEdit.text.toString()
            client!!.start()
        }

        // Change: "Back" button returns to the menu
        backButton.setOnClickListener {
            stopGame()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopGame()
    }

    private fun showGame(drawView: DrawView) {
        this.drawView = drawView
        menu.visibility = View.GONE
        layout.addView(drawView, 0)
        backButton.visibility = View.VISIBLE
    }

    // Change: closes the connection and shows the menu again
    private fun stopGame() {
        server?.close()
        server = null
        client?.close()
        client = null
        layout.removeView(drawView)
        drawView = null
        backButton.visibility = View.GONE
        menu.visibility = View.VISIBLE
    }

    private fun getMyIp(): String {
        for (networkInterface in NetworkInterface.getNetworkInterfaces()) {
            for (address in networkInterface.inetAddresses) {
                if (!address.isLoopbackAddress && address is Inet4Address) {
                    return address.hostAddress ?: "?"
                }
            }
        }
        return "?"
    }
}
