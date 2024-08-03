package com.projectth.mobile.securityarea.printer;

import android.content.Context;
import android.os.Handler;

import com.projectth.mobile.securityarea.printer.bt.BtService;
import com.projectth.mobile.securityarea.printer.wifi.WifiService;


public class PrinterClassFactory {
	public static PrinterClass create(int type, Context _context, Handler _mhandler, Handler _handler){
        if(type==0){
            return (PrinterClass) new BtService(_context,_mhandler, _handler);
        }else if(type==1){
            return (PrinterClass) new WifiService(_context,_mhandler, _handler);
        }
		return null;
  }

}
