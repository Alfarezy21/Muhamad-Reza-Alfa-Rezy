package com.mycompany.pbo_praktekp14;

public class PenjualanMember implements Transaksi {

    @Override
    public void prosesTransaksi() {
        System.out.println("=== PENJUALAN MEMBER ===");
        // proses penjualan dengan diskon
    }
}