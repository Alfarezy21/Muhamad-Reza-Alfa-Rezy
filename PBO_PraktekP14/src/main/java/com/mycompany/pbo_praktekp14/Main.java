package com.mycompany.pbo_praktekp14;

import java.util.Scanner;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.SQLException;

public class Main {

    static Scanner input = new Scanner(System.in);

    public static void main(String[] args) {

        System.out.println("================================");
        System.out.println("     SISTEM MINIMARKET JAVA");
        System.out.println("================================");

        Connection conn = KoneksiDB.getConnection();

        if (conn == null) {
            System.out.println("Database tidak terhubung!");
            return;
        }

        try {
            // INPUT DATA BARANG
            System.out.println("\n=== INPUT DATA BARANG ===");

            System.out.print("ID Barang : ");
            String idBarang = input.nextLine();

            System.out.print("Nama Barang : ");
            String namaBarang = input.nextLine();

            System.out.print("Harga : ");
            double harga = input.nextDouble();

            System.out.print("Stok : ");
            int stok = input.nextInt();
            input.nextLine();

            String sqlBarang =
                "INSERT INTO barang (id_barang, nama_barang, harga, stok) " +
                "VALUES (?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE " +
                "nama_barang=VALUES(nama_barang), " +
                "harga=VALUES(harga), stok=VALUES(stok)";

            PreparedStatement psBarang =
                conn.prepareStatement(sqlBarang);

            psBarang.setString(1, idBarang);
            psBarang.setString(2, namaBarang);
            psBarang.setDouble(3, harga);
            psBarang.setInt(4, stok);

            psBarang.executeUpdate();

            System.out.println("Data barang berhasil disimpan!");

            // TRANSAKSI PENJUALAN
            System.out.println("\n=== TRANSAKSI PENJUALAN ===");

            System.out.print(
                "Kode Member (kosong jika non-member): "
            );
            String kodeMember = input.nextLine();

            boolean member = !kodeMember.trim().isEmpty();

            // POLYMORPHISM INTERFACE
            Transaksi transaksi;

            if (member) {
                transaksi = new PenjualanMember();
            } else {
                transaksi = new PenjualanReguler();
            }

            transaksi.prosesTransaksi();

            System.out.print("Pilih Paket Bundling? (Y/T): ");
            String pilihanPaket = input.nextLine();

            double total;
            int jumlah = 1;

            if (pilihanPaket.equalsIgnoreCase("Y")) {

                System.out.println("\nPilih Paket:");
                System.out.println(
                    "1. Hemat Sehat (Aqua + Roti) - Rp 8.000"
                );

                System.out.print("Masukkan pilihan: ");
                int paket = input.nextInt();
                input.nextLine();

                if (paket == 1) {
                    total = 8000;
                } else {
                    System.out.println("Paket tidak tersedia!");
                    return;
                }

            } else {
                System.out.print("Jumlah barang dibeli: ");
                jumlah = input.nextInt();
                input.nextLine();

                total = harga * jumlah;
            }

            double diskon = member ? total * 0.10 : 0;
            double totalBayar = total - diskon;

            System.out.println("\n=== RINCIAN PEMBAYARAN ===");
            System.out.println("Total Belanja : Rp " + total);
            System.out.println("Diskon Member : Rp " + diskon);
            System.out.println("Total Bayar   : Rp " + totalBayar);

            // METODE PEMBAYARAN
            System.out.println("\nMetode Pembayaran:");
            System.out.println("1. Tunai");
            System.out.println("2. Transfer");

            System.out.print("Pilih metode: ");
            int metode = input.nextInt();
            input.nextLine();

            String metodeBayar;

            if (metode == 1) {
                metodeBayar = "Tunai";

                System.out.print("Uang diterima: Rp ");
                double uang = input.nextDouble();
                input.nextLine();

                if (uang < totalBayar) {
                    System.out.println(
                        "Uang pembayaran tidak mencukupi!"
                    );
                    return;
                }

                System.out.println(
                    "Kembalian: Rp " + (uang - totalBayar)
                );

            } else if (metode == 2) {
                metodeBayar = "Transfer";
                System.out.println("Silakan lakukan transfer.");
            } else {
                System.out.println("Metode tidak tersedia!");
                return;
            }

            // SIMPAN TRANSAKSI KE DATABASE
            conn.setAutoCommit(false);

            try {
                String kodeTransaksi =
                    "TRX" + System.currentTimeMillis() % 10000000;

                String sqlTransaksi =
                    "INSERT INTO transaksi " +
                    "(kode_transaksi, total, diskon, total_bayar, " +
                    "metode_pembayaran, status_member) " +
                    "VALUES (?, ?, ?, ?, ?, ?)";

                PreparedStatement psTransaksi =
                    conn.prepareStatement(
                        sqlTransaksi,
                        Statement.RETURN_GENERATED_KEYS
                    );

                psTransaksi.setString(1, kodeTransaksi);
                psTransaksi.setDouble(2, total);
                psTransaksi.setDouble(3, diskon);
                psTransaksi.setDouble(4, totalBayar);
                psTransaksi.setString(5, metodeBayar);
                psTransaksi.setString(
                    6, member ? "MEMBER" : "NON-MEMBER"
                );

                psTransaksi.executeUpdate();

                ResultSet rs =
                    psTransaksi.getGeneratedKeys();

                if (!rs.next()) {
                    throw new SQLException(
                        "ID transaksi gagal dibuat."
                    );
                }

                int idTransaksi = rs.getInt(1);

                // SIMPAN DETAIL TRANSAKSI
                String sqlDetail =
                    "INSERT INTO detail_transaksi " +
                    "(id_transaksi, id_barang, jumlah, harga, subtotal) " +
                    "VALUES (?, ?, ?, ?, ?)";

                PreparedStatement psDetail =
                    conn.prepareStatement(sqlDetail);

                psDetail.setInt(1, idTransaksi);
                psDetail.setString(2, idBarang);
                psDetail.setInt(3, jumlah);
                psDetail.setDouble(4, total / jumlah);
                psDetail.setDouble(5, total);

                psDetail.executeUpdate();

                // UPDATE STOK BARANG
                String sqlStok =
                    "UPDATE barang SET stok = stok - ? " +
                    "WHERE id_barang = ? AND stok >= ?";

                PreparedStatement psStok =
                    conn.prepareStatement(sqlStok);

                psStok.setInt(1, jumlah);
                psStok.setString(2, idBarang);
                psStok.setInt(3, jumlah);

                int hasil = psStok.executeUpdate();

                if (hasil == 0) {
                    throw new SQLException(
                        "Stok barang tidak mencukupi!"
                    );
                }

                conn.commit();

                System.out.println("\n================================");
                System.out.println("     TRANSAKSI BERHASIL");
                System.out.println("================================");
                System.out.println(
                    "Kode Transaksi : " + kodeTransaksi
                );
                System.out.println(
                    "Nama Barang    : " + namaBarang
                );
                System.out.println(
                    "Total          : Rp " + total
                );
                System.out.println(
                    "Diskon         : Rp " + diskon
                );
                System.out.println(
                    "Total Bayar    : Rp " + totalBayar
                );
                System.out.println(
                    "Metode Bayar   : " + metodeBayar
                );
                System.out.println(
                    "Status Member  : " +
                    (member ? "MEMBER" : "NON-MEMBER")
                );
                System.out.println("================================");
                System.out.println("Terima Kasih!");

            } catch (SQLException e) {
                conn.rollback();
                System.out.println(
                    "Transaksi gagal: " + e.getMessage()
                );
            } finally {
                conn.setAutoCommit(true);
            }

        } catch (Exception e) {
            System.out.println(
                "Terjadi kesalahan: " + e.getMessage()
            );
        } finally {
            try {
                conn.close();
            } catch (SQLException e) {
                System.out.println(e.getMessage());
            }
        }
    }
}