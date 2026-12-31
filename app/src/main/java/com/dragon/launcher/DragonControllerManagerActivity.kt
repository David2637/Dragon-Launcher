package com.dragon.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.hardware.input.InputManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class DragonControllerManagerActivity : Activity(), InputManager.InputDeviceListener {
    private lateinit var inputManager: InputManager
    private lateinit var deviceList: LinearLayout
    private lateinit var statusText: TextView
    private lateinit var testText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        inputManager = getSystemService(Context.INPUT_SERVICE) as InputManager
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(30, 22, 30, 22)
            setBackgroundColor(0xFF080D19.toInt())
        }
        root.addView(TextView(this).apply {
            text = "DRAGON CONTROLLER MANAGER"
            textSize = 27f
            setTextColor(0xFFFFFFFF.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "View connected gamepads, open Bluetooth pairing and test controller buttons and sticks."
            textSize = 14f
            setTextColor(0xFFBFC9D8.toInt())
            setPadding(0, 7, 0, 14)
        })
        statusText = TextView(this).apply { textSize = 16f; setTextColor(0xFF42B7D8.toInt()); setPadding(0, 5, 0, 12) }
        root.addView(statusText)
        root.addView(Button(this).apply {
            text = "PAIR / CONNECT A BLUETOOTH CONTROLLER"
            isFocusable = true
            setOnClickListener {
                try { startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
                catch (_: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
            }
        })
        root.addView(TextView(this).apply {
            text = "CONNECTED CONTROLLERS"
            textSize = 17f
            setTextColor(0xFF42B7D8.toInt())
            setPadding(0, 18, 0, 8)
        })
        deviceList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(deviceList) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "CONTROLLER TEST"
            textSize = 17f
            setTextColor(0xFF42B7D8.toInt())
            setPadding(0, 12, 0, 6)
        })
        testText = TextView(this).apply {
            text = "Press a controller button or move a stick after selecting this screen."
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(12, 12, 12, 12)
            setBackgroundColor(0xFF182338.toInt())
            minHeight = 64
            gravity = Gravity.CENTER_VERTICAL
        }
        root.addView(testText)
        root.addView(Button(this).apply { text = "REFRESH"; isFocusable = true; setOnClickListener { refreshDevices() } })
        root.addView(Button(this).apply { text = "BACK TO DRAGON STUDIO"; isFocusable = true; setOnClickListener { finish() } })
        setContentView(root)
        refreshDevices()
    }

    override fun onResume() {
        super.onResume()
        inputManager.registerInputDeviceListener(this, Handler(Looper.getMainLooper()))
        refreshDevices()
    }

    override fun onPause() {
        inputManager.unregisterInputDeviceListener(this)
        super.onPause()
    }

    private fun isController(device: InputDevice): Boolean {
        return (device.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
            (device.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
    }

    private fun refreshDevices() {
        deviceList.removeAllViews()
        val devices = mutableListOf<InputDevice>()
        for (id in inputManager.inputDeviceIds) {
            val device = inputManager.getInputDevice(id)
            if (device != null && !device.isVirtual && isController(device)) devices.add(device)
        }
        statusText.text = if (devices.isEmpty()) "No game controllers detected." else "${devices.size} controller(s) connected"
        if (devices.isEmpty()) {
            deviceList.addView(TextView(this).apply {
                text = "Switch on your controller, put it into pairing mode, then choose the Bluetooth button above. USB controllers are also supported when Fire TV recognises them."
                textSize = 15f
                setTextColor(0xFFE0E6F0.toInt())
                setPadding(8, 12, 8, 18)
            })
        } else devices.forEach { device ->
            val sourceLabels = mutableListOf<String>()
            if ((device.sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD) sourceLabels.add("Gamepad")
            if ((device.sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) sourceLabels.add("Joystick")
            if ((device.sources and InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD) sourceLabels.add("D-pad")
            val sources = sourceLabels.distinct().joinToString(" • ")
            deviceList.addView(TextView(this).apply {
                text = "${device.name}\n${sources.ifBlank { "Controller" }}  •  ID ${device.id}\nVendor ${device.vendorId}  •  Product ${device.productId}"
                textSize = 15f
                setTextColor(0xFFFFFFFF.toInt())
                setPadding(12, 12, 12, 12)
                setBackgroundColor(0xFF182338.toInt())
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 8 })
        }
    }

    override fun onInputDeviceAdded(deviceId: Int) = refreshDevices()
    override fun onInputDeviceRemoved(deviceId: Int) = refreshDevices()
    override fun onInputDeviceChanged(deviceId: Int) = refreshDevices()

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.deviceId >= 0) {
            val device = InputDevice.getDevice(event.deviceId)
            if (device != null && isController(device)) {
                testText.text = "Button: ${KeyEvent.keyCodeToString(event.keyCode)}\nController: ${device.name}"
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        val device = InputDevice.getDevice(event.deviceId)
        if (device != null && isController(device) && event.action == MotionEvent.ACTION_MOVE) {
            val x = event.getAxisValue(MotionEvent.AXIS_X)
            val y = event.getAxisValue(MotionEvent.AXIS_Y)
            val rx = event.getAxisValue(MotionEvent.AXIS_RX)
            val ry = event.getAxisValue(MotionEvent.AXIS_RY)
            testText.text = "Stick input detected\nLeft: X ${"%.2f".format(x)}  Y ${"%.2f".format(y)}\nRight: X ${"%.2f".format(rx)}  Y ${"%.2f".format(ry)}"
            return true
        }
        return super.onGenericMotionEvent(event)
    }
}
