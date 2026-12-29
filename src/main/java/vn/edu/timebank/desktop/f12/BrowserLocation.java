package vn.edu.timebank.desktop.f12;

import java.io.IOException;
import java.util.Map;
import vn.edu.timebank.desktop.BrowserInput;

/** Receives one location selected in the default browser. */
final class BrowserLocation extends BrowserInput<BrowserLocation.Fix> {
    record Fix(LocationPoint point, int accuracy) {}

    BrowserLocation() throws IOException {
        super(Map.of("","/desktop/gps.html","place.js","/static/place.js","gps.js","/desktop/gps.js"),raw -> {
            String[] v=raw.split(",",-1);
            if(v.length!=3) throw new IllegalArgumentException();
            var fix=new Fix(new LocationPoint(Double.parseDouble(v[0]),Double.parseDouble(v[1])),Integer.parseInt(v[2]));
            if(fix.accuracy()<0)throw new IllegalArgumentException();
            return fix;
        });
    }
}
