package com.survey.report;

import android.Manifest;
import android.annotation.TargetApi;
import android.content.Context;
import android.os.Build;
import android.telephony.CellIdentityLte;
import android.telephony.CellIdentityNr;
import android.telephony.CellInfo;
import android.telephony.CellInfoLte;
import android.telephony.CellInfoNr;
import android.telephony.CellSignalStrength;
import android.telephony.CellSignalStrengthLte;
import android.telephony.CellSignalStrengthNr;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import java.util.List;

@CapacitorPlugin(
    name = "SignalReader",
    permissions = {
        @Permission(alias = "signal", strings = { Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.READ_PHONE_STATE })
    }
)
public class SignalReaderPlugin extends Plugin {

    @PluginMethod
    public void read(PluginCall call) {
        if (getPermissionState("signal") != PermissionState.GRANTED) {
            requestPermissionForAlias("signal", call, "permCallback");
            return;
        }
        doRead(call);
    }

    @PermissionCallback
    private void permCallback(PluginCall call) {
        if (getPermissionState("signal") == PermissionState.GRANTED) {
            doRead(call);
        } else {
            call.reject("Permission denied. Allow Location and Phone access for this app.");
        }
    }

    private static void put(JSObject o, String k, int v) {
        if (v != Integer.MAX_VALUE) o.put(k, v);
    }

    private void doRead(PluginCall call) {
        try {
            TelephonyManager tm = (TelephonyManager) getContext().getSystemService(Context.TELEPHONY_SERVICE);
            JSObject lte = null;
            JSObject nr = null;
            List<CellInfo> cells = tm.getAllCellInfo();
            if (cells != null) {
                for (CellInfo ci : cells) {
                    if (ci instanceof CellInfoLte) {
                        if (lte == null || ci.isRegistered()) lte = lteInfo((CellInfoLte) ci);
                    } else if (Build.VERSION.SDK_INT >= 29 && ci instanceof CellInfoNr) {
                        if (nr == null || ci.isRegistered()) nr = nrInfo((CellInfoNr) ci);
                    }
                }
            }
            if (nr == null && Build.VERSION.SDK_INT >= 29) {
                SignalStrength ss = tm.getSignalStrength();
                if (ss != null) {
                    for (CellSignalStrength s : ss.getCellSignalStrengths()) {
                        if (s instanceof CellSignalStrengthNr) {
                            nr = nrFromStrength((CellSignalStrengthNr) s);
                            break;
                        }
                    }
                }
            }
            JSObject out = new JSObject();
            if (lte != null) out.put("lte", lte);
            if (nr != null) out.put("nr", nr);
            call.resolve(out);
        } catch (Exception e) {
            call.reject("Could not read signal: " + e.getMessage());
        }
    }

    private JSObject lteInfo(CellInfoLte c) {
        JSObject o = new JSObject();
        CellSignalStrengthLte s = c.getCellSignalStrength();
        put(o, "rsrp", s.getRsrp());
        put(o, "rsrq", s.getRsrq());
        if (Build.VERSION.SDK_INT >= 26) {
            int v = s.getRssnr();
            if (v != Integer.MAX_VALUE) {
                double d = Math.abs(v) > 40 ? v / 10.0 : v;
                o.put("sinr", Math.round(d * 10) / 10.0);
            }
        }
        CellIdentityLte id = c.getCellIdentity();
        int eci = id.getCi();
        if (eci != Integer.MAX_VALUE) {
            o.put("eci", eci);
            o.put("enb", eci >> 8);
        }
        put(o, "pci", id.getPci());
        return o;
    }

    @TargetApi(29)
    private JSObject nrFromStrength(CellSignalStrengthNr s) {
        JSObject o = new JSObject();
        put(o, "rsrp", s.getSsRsrp());
        put(o, "rsrq", s.getSsRsrq());
        put(o, "sinr", s.getSsSinr());
        return o;
    }

    @TargetApi(29)
    private JSObject nrInfo(CellInfoNr c) {
        JSObject o = nrFromStrength((CellSignalStrengthNr) c.getCellSignalStrength());
        CellIdentityNr id = (CellIdentityNr) c.getCellIdentity();
        put(o, "pci", id.getPci());
        return o;
    }
}
