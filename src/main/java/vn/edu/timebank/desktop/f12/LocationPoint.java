package vn.edu.timebank.desktop.f12;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** A search can be precise. Published job positions always use 3 decimals. */
public record LocationPoint(double lat, double lng) {
    public LocationPoint {
        if (!(Math.abs(lat)<=90 && Math.abs(lng)<=180))
            throw new IllegalArgumentException("Vĩ độ từ -90 đến 90, kinh độ từ -180 đến 180.");
    }
    public static LocationPoint parse(String value) {
        String[] v=value.strip().split(",",-1);
        if (v.length!=2 || !v[0].strip().matches("-?[0-9]+(\\.[0-9]+)?") || !v[1].strip().matches("-?[0-9]+(\\.[0-9]+)?"))
            throw new IllegalArgumentException("Nhập vĩ độ, kinh độ theo mẫu 21.028, 105.852.");
        return new LocationPoint(Double.parseDouble(v[0]),Double.parseDouble(v[1]));
    }
    public BigDecimal publicLat(){return BigDecimal.valueOf(lat).setScale(3,RoundingMode.HALF_UP);}
    public BigDecimal publicLng(){return BigDecimal.valueOf(lng).setScale(3,RoundingMode.HALF_UP);}
    public String coordinates(){return BigDecimal.valueOf(lat).toPlainString()+", "+BigDecimal.valueOf(lng).toPlainString();}
    public String published(){return publicLat()+", "+publicLng();}
}
