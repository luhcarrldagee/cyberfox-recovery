package com.cyberfox.recovery

import android.app.PendingIntent
import android.content.*
import android.hardware.usb.*
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF090D14)
private val Panel = Color(0xFF141C28)
private val Blue = Color(0xFF398BFF)
private val Muted = Color(0xFF9BAAC0)

class MainActivity : ComponentActivity() {
 private val action = "com.cyberfox.recovery.USB_PERMISSION"
 private lateinit var manager: UsbManager
 private val devices = mutableStateListOf<UsbDevice>()
 private var usbStatus by mutableStateOf("No USB device detected")
 private val receiver = object : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
   if (intent.action == action) usbStatus = if(intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED,false)) "USB permission granted" else "USB permission denied"
   else refreshUsb()
  }
 }
 override fun onCreate(savedInstanceState: Bundle?) {
  super.onCreate(savedInstanceState)
  manager = getSystemService(USB_SERVICE) as UsbManager
  val f = IntentFilter().apply { addAction(action); addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED); addAction(UsbManager.ACTION_USB_DEVICE_DETACHED) }
  if(Build.VERSION.SDK_INT >= 33) registerReceiver(receiver,f,RECEIVER_NOT_EXPORTED) else @Suppress("DEPRECATION") registerReceiver(receiver,f)
  refreshUsb()
  setContent { App(Build.MODEL,Build.MANUFACTURER,Build.VERSION.RELEASE,Build.VERSION.SDK_INT,Build.FINGERPRINT,devices,usbStatus,::refreshUsb,::requestUsb,::rootCheck) }
 }
 private fun refreshUsb() {
  devices.clear(); devices.addAll(manager.deviceList.values)
  usbStatus = if(devices.isEmpty()) "Connect a phone or enter fastboot mode, then scan" else devices.size.toString()+" USB device(s) detected"
 }
 private fun requestUsb(d: UsbDevice) {
  val pi = PendingIntent.getBroadcast(this,0,Intent(action).setPackage(packageName),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  manager.requestPermission(d,pi)
 }
 private fun rootCheck(): String = try {
  val p=Runtime.getRuntime().exec(arrayOf("su","-c","id")); val out=p.inputStream.bufferedReader().readText().trim()
  if(p.waitFor()==0 && out.contains("uid=0")) "Root access available" else "Root not granted or unavailable"
 } catch (_:Exception) { "Root not available or not granted" }
 override fun onDestroy() { runCatching { unregisterReceiver(receiver) }; super.onDestroy() }
}

@Composable
private fun App(model:String,maker:String,android:String,sdk:Int,fingerprint:String,devices:List<UsbDevice>,usb:String,refresh:()->Unit,request:(UsbDevice)->Unit,root:()->String) {
 var page by remember { mutableStateOf("Overview") }
 var rootStatus by remember { mutableStateOf("Not checked") }
 var expanded by remember { mutableStateOf(false) }
 MaterialTheme(colorScheme=darkColorScheme(primary=Blue,background=Ink,surface=Panel)) {
  Row(Modifier.fillMaxSize().background(Ink)) {
   Column(Modifier.width(68.dp).fillMaxHeight().padding(top=16.dp),horizontalAlignment=Alignment.CenterHorizontally) {
    Text("CF",color=Blue,fontSize=24.sp,fontWeight=FontWeight.Black)
    listOf("Overview","Device","USB","Recovery","Backups","Rescue").forEach { p ->
     IconButton(onClick={page=p}) { Icon(when(p){"Overview"->Icons.Default.Dashboard;"Device"->Icons.Default.Smartphone;"USB"->Icons.Default.Usb;"Recovery"->Icons.Default.Build;"Backups"->Icons.Default.Save;else->Icons.Default.HealthAndSafety},p,tint=if(page==p) Blue else Muted) }
    }
   }
   Column(Modifier.fillMaxSize().padding(end=14.dp,top=18.dp,bottom=16.dp)) {
    Text("CYBERFOX",color=Color.White,fontSize=22.sp,fontWeight=FontWeight.ExtraBold,letterSpacing=2.sp)
    Text("RECOVERY COMMAND CENTER  •  BETA 0.1",color=Muted,fontSize=10.sp)
    Spacer(Modifier.height(18.dp))
    when(page) {
     "Overview" -> LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp)) {
      item { Text("System overview",color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold) }
      item { Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) { Metric("DEVICE",model,Modifier.weight(1f)); Metric("ANDROID",android,Modifier.weight(1f)) } }
      item { CardBlock("Local device",maker+" "+model,"Android "+android+" • On-device management") }
      item { CardBlock("USB connection",usb,"USB host detection is active") }
      item { CardBlock("Root access",rootStatus,"Checked only when you request it") }
      item { Button(onClick=refresh,modifier=Modifier.fillMaxWidth()) { Icon(Icons.Default.Refresh,null); Spacer(Modifier.width(8.dp)); Text("Refresh USB devices") } }
      item { OutlinedButton(onClick={rootStatus=root()},modifier=Modifier.fillMaxWidth()) { Text("Check root availability") } }
      item { Text("Safety mode: read-only",color=Color(0xFF73D6A0),fontWeight=FontWeight.SemiBold) }
     }
     "Device" -> Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
      Text("Device intelligence",color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
      CardBlock("Manufacturer",maker,"Detected from Android system properties")
      CardBlock("Model",model,"Build model")
      CardBlock("Android",android,"API level "+sdk)
      OutlinedButton(onClick={expanded=!expanded}) { Text(if(expanded)"Hide fingerprint" else "Show build fingerprint") }
      if(expanded) CardBlock("Build fingerprint",fingerprint,"Use this to confirm exact build compatibility")
     }
     "USB" -> Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
      Text("USB device bridge",color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold)
      Text(usb,color=Muted)
      Button(onClick=refresh,modifier=Modifier.fillMaxWidth()) { Text("Scan USB") }
      if(devices.isEmpty()) CardBlock("Waiting for device","Connect a phone using USB OTG","For fastboot, boot the connected phone into bootloader mode.")
      devices.forEach { d ->
       CardBlock("USB device","Vendor "+d.vendorId.toString(16)+" • Product "+d.productId.toString(16),"Device ID "+d.deviceId+" • "+d.interfaceCount+" interface(s)")
       OutlinedButton(onClick={request(d)},modifier=Modifier.fillMaxWidth()) { Text("Request USB permission") }
      }
      Text("Beta limitation: USB detection and permission are active; ADB-host and fastboot command transport are not yet implemented.",color=Muted,fontSize=12.sp)
     }
     "Recovery" -> Info("Recovery Center","Verified TWRP, OrangeFox and CyberFox recovery discovery and downloads are the next module.",listOf("TWRP","OrangeFox","CyberFox"))
     "Backups" -> Info("Backup Vault","Backup export/import and checksum verification are planned. No partitions are modified in this beta.",listOf("boot","vendor_boot","init_boot","dtbo"))
     else -> Info("Rescue Center","Guided diagnostics are planned. Flashing and slot changes remain disabled until image compatibility is verified.",listOf("Bootloop checklist","Recovery diagnostics","Slot information"))
    }
   }
  }
 }
}
@Composable private fun Info(title:String,desc:String,items:List<String>) { Column(verticalArrangement=Arrangement.spacedBy(12.dp)) { Text(title,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.Bold); Text(desc,color=Muted); items.forEach { CardBlock(it,"Planned module","Not enabled in this beta") } } }
@Composable private fun Metric(label:String,value:String,modifier:Modifier=Modifier) { Column(modifier.background(Panel,RoundedCornerShape(14.dp)).padding(14.dp)) { Text(label,color=Muted,fontSize=10.sp,fontWeight=FontWeight.Bold); Text(value,color=Color.White,fontSize=17.sp,fontWeight=FontWeight.Bold) } }
@Composable private fun CardBlock(title:String,value:String,detail:String) { Column(Modifier.fillMaxWidth().background(Panel,RoundedCornerShape(14.dp)).padding(14.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) { Text(title,color=Blue,fontSize=11.sp,fontWeight=FontWeight.Bold); Text(value,color=Color.White,fontWeight=FontWeight.SemiBold); Text(detail,color=Muted,fontSize=11.sp) } }
