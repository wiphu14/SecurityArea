package com.projectth.mobile.securityarea.printer.bt;

import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Toast;

import com.projectth.mobile.securityarea.printer.BlueToothService;
import com.projectth.mobile.securityarea.printer.Device;
import com.projectth.mobile.securityarea.printer.PrintService;
import com.projectth.mobile.securityarea.printer.PrinterClass;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;


public class BtService extends PrintService implements PrinterClass {

	private static final String TAG = null;
	Context context;
	Handler mhandler, handler;
	public static BlueToothService mBTService = null;
	private static final Object lock1 = new Object();

	public BtService(Context _context, Handler _mhandler, Handler _handler) {
		context = _context;
		mhandler = _mhandler;
		handler = _handler;
		mBTService = new BlueToothService(context, mhandler);

		mBTService.setOnReceive(new BlueToothService.OnReceiveDataHandleEvent() {
			@Override
			public void OnReceive(final BluetoothDevice device) {
				// TODO Auto-generated method stub
				if (device != null) {
					Device d = new Device();
					d.deviceName = device.getName();
					d.deviceAddress = device.getAddress();
					Message msg = new Message();
					msg.what = 1;
					msg.obj = d;
					handler.sendMessage(msg);
					setState(STATE_SCANING);
					Log.i(TAG, "OnReceive: device:"+d.deviceName+"["+d.deviceAddress+"]");
				} else {
					Message msg = new Message();
					msg.what = 8;
					handler.sendMessage(msg);
				}
			}
		});
	}

	@Override
	public boolean open(Context context) {
		// TODO Auto-generated method stub
		mBTService.OpenDevice();
		return true;
	}

	@Override
	public boolean close(Context context) {
		// TODO Auto-generated method stub
		mBTService.CloseDevice();
		return false;
	}

	@Override
	public void scan() {
		// TODO Auto-generated method stub
		if (!mBTService.IsOpen()) {// 开启设备
			mBTService.OpenDevice();
			return;
		}
		if (mBTService.getState() == STATE_SCANING)
			return;

		new Thread() {
			public void run() {
				mBTService.ScanDevice();
			}
		}.start();
	}

	@Override
	public boolean connect(String device) {
		// TODO Auto-generated method stub
		if (mBTService.getState() == STATE_SCANING) {
			stopScan();
		}
		if (mBTService.getState() == STATE_CONNECTING) {
			return false;
		}
		if (mBTService.getState() == STATE_CONNECTED) {
			mBTService.DisConnected();
		}
		mBTService.ConnectToDevice(device);// 连接设备
		return true;
	}

	@Override
	public boolean disconnect() {
		// TODO Auto-generated method stub
		mBTService.DisConnected();
		return true;
	}

	@Override
	public int getState() {
		// TODO Auto-generated method stub
		return mBTService.getState();
	}

	@Override
	public boolean write(byte[] buffer) {
		if (getState() != PrinterClass.STATE_CONNECTED) {
			int stringId = context.getResources().getIdentifier("str_lose", "string", context.getPackageName());
			Toast toast = Toast.makeText(context, context.getResources().getString(stringId), Toast.LENGTH_SHORT);
			toast.show();
			return false;
		}

		int packageSize = 20480;
		if (buffer.length < packageSize) {
			mBTService.write(buffer);
		} else {
			for (int j = 0; j < buffer.length; j += packageSize) {
				byte[] btPackage = new byte[packageSize];
				if (buffer.length - j < packageSize) {
					btPackage = new byte[buffer.length - j];
				}
				System.arraycopy(buffer, j, btPackage, 0, btPackage.length);
				mBTService.write(btPackage);
				SystemClock.sleep(300);
			}

		}

		return true;
	}

	@Override
	public boolean printText(String textStr) {
		// TODO Auto-generated method stub

		/*
		 * byte[] buffer = getText(textStr);
		 *
		 * if (buffer.length <= 100) { return write(buffer); } int sendSize =
		 * 100; int issendfull=0; for (int j = 0; j < buffer.length; j +=
		 * sendSize) {
		 *
		 * byte[] btPackage = new byte[sendSize]; if (buffer.length - j <
		 * sendSize) { btPackage = new byte[buffer.length - j]; }
		 * System.arraycopy(buffer, j, btPackage, 0, btPackage.length);
		 * write(btPackage);
		 *
		 * try { Thread.sleep(86); } catch (InterruptedException e) { // TODO
		 * Auto-generated catch block e.printStackTrace(); } }
		 *
		 * return true;
		 */
		return write(getText(textStr));
	}



	@Override
	public boolean printImage(Bitmap bitmap) {
		if (getBufferState(10000)) {
			write(getImage(bitmap));
			return write(new byte[] { 0x0a });
		}
//		return false;

		//return write(getImageRaster(bitmap));
		return write(getImagePoint(bitmap));
	}



	@Override
	public boolean printUnicode(String textStr) {
		// TODO Auto-generated method stub
		return write(getTextUnicode(textStr));
	}

	@Override
	public boolean printUnicode_1F30(String textStr) {
		byte[] byteText=getTextUnicode(textStr);
		int msgSize=byteText.length;
		byte[] btcmd = new byte[4];
		btcmd[0] = 0x1F;
		btcmd[1] = 0x30;
		btcmd[2] = (byte) (msgSize >>> 8);
		btcmd[3] = (byte) (msgSize & 0xff);
		write(btcmd);
		return write(byteText);
	}

	@Override
	public boolean IsOpen() {
		// TODO Auto-generated method stub
		return mBTService.IsOpen();
	}

	@Override
	public void stopScan() {
		// TODO Auto-generated method stub
		if (getState() == PrinterClass.STATE_SCANING) {
			mBTService.StopScan();
			mBTService.setState(PrinterClass.STATE_SCAN_STOP);
		}
	}

	@Override
	public void setState(int state) {
		// TODO Auto-generated method stub
		mBTService.setState(state);
	}

	@Override
	public List<Device> getDeviceList() {
		List<Device> devList = new ArrayList<Device>();
		// TODO Auto-generated method stub
		Set<BluetoothDevice> devices = mBTService.GetBondedDevice();
		for (BluetoothDevice bluetoothDevice : devices) {
			Device d = new Device();
			d.deviceName = bluetoothDevice.getName();
			d.deviceAddress = bluetoothDevice.getAddress();
			devList.add(d);
		}
		return devList;
	}

	private boolean getBufferState(int sleepTime) {
		PrintService.getState = true;
		for (int i = 0; i < sleepTime; i++) {
			write(new byte[] { 0x1b, 0x76 });
			if (!PrintService.getState) {
				PrintService.getState = false;
				return true;
			}
			try {
				Thread.sleep(1);
			} catch (InterruptedException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		PrintService.getState = false;
		return false;
	}

	@Override
	public boolean printImage2(Bitmap bitmap) {
		write(getImage(bitmap));
		return write(new byte[] { 0x0a });
	}

	@Override
	public boolean printQrCode(String message) {
		byte[] bt=getText(message);
		int msgSize = bt.length;
		byte[] btcmd = new byte[4+msgSize];
		if (msgSize > 0) {
			btcmd[0] = 0x1F;
			btcmd[1] = 0x11;
			btcmd[2] = (byte) (msgSize >>> 8);
			btcmd[3] = (byte) (msgSize & 0xff);
		}
		System.arraycopy(bt,0,btcmd,4,msgSize);
		return write(btcmd);
	}

	@Override
	public boolean printBarCode(String message) {
		try {
			byte[] cmd_head = new byte[]{0x1D, 0x6B, 0x49, 0x00};
			byte[] context = message.getBytes("GBK");
			//if (context.length < 9) {
				cmd_head[3] = (byte) (context.length);
				if (PrintService.pl().IsOpen()) {
					write(cmd_head);
					write(context);
				}
			//}
		} catch (Exception ex) {
			Log.e(TAG, "printBarCode: " + ex.getMessage());
		}
		return false;
	}

	@Override
	public boolean printImageGray(Bitmap bitmap) {
		return write(getImageGray(bitmap));
	}

	@Override
	public boolean printRasterImage(Bitmap bitmap) {
		return write(getImageRaster(bitmap));
	}

	@Override
	public boolean printDiscreteImage(Bitmap bitmap) {
		Bitmap bmp=convertGreyImgByFloyd(toGrayscale(bitmap));
//		byte[] bytes = getByteByBitmap(bmp);
		return write2(getImageRaster(bmp));
	}

	public boolean write2(byte[] buffer) {
		if (getState() != PrinterClass.STATE_CONNECTED) {
			int stringId = context.getResources().getIdentifier("str_lose", "string", context.getPackageName());
			Toast toast = Toast.makeText(context, context.getResources().getString(stringId), Toast.LENGTH_SHORT);
			toast.show();
			return false;
		}
		mBTService.write(buffer);

		return true;
	}
}
