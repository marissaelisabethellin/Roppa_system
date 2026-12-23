-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Dec 22, 2026 at 04:26 PM
-- Server version: 10.4.32-MariaDB
-- PHP Version: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `roppa_db`
--

-- --------------------------------------------------------

--
-- Table structure for table `detail_pesanan`
--

CREATE TABLE `detail_pesanan` (
  `idDetail` int(11) NOT NULL,
  `idPesanan` int(11) NOT NULL,
  `idProduk` int(11) NOT NULL,
  `jumlah` int(11) NOT NULL CHECK (`jumlah` > 0),
  `hargaSatuan` double NOT NULL CHECK (`hargaSatuan` >= 0),
  `catatan` varchar(255) DEFAULT NULL,
  `barItem` varchar(100) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `pengguna`
--

CREATE TABLE `pengguna` (
  `idPengguna` int(11) NOT NULL,
  `nama` varchar(100) NOT NULL,
  `username` varchar(50) NOT NULL,
  `passwordHash` char(64) NOT NULL,
  `peran` enum('OWNER','KASIR','BARISTA') NOT NULL,
  `aktif` tinyint(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `pengguna`
--

INSERT INTO `pengguna` (`idPengguna`, `nama`, `username`, `passwordHash`, `peran`, `aktif`) VALUES
(1, 'Owner Roppa', 'owner', '43a0d17178a9d26c9e0fe9a74b0b45e38d32f27aed887a008a54bf6e033bf7b9', 'OWNER', 1),
(2, 'Kasir Roppa', 'kasir', 'f02b7c1e519e4fa436147f7e1399974f9510aa9c8e0cb8be29151eb540f9d214', 'KASIR', 1),
(3, 'Barista Roppa', 'barista', '7d551a4fb421bae4957db1baa81c617a80a5a7b5fa173660cc0db0be511f95a7', 'BARISTA', 1);

-- --------------------------------------------------------

--
-- Table structure for table `pesanan`
--

CREATE TABLE `pesanan` (
  `idPesanan` int(11) NOT NULL,
  `nomorPesanan` varchar(30) NOT NULL,
  `waktuPemesanan` datetime NOT NULL DEFAULT current_timestamp(),
  `waktuDiubah` datetime NOT NULL DEFAULT current_timestamp() ON UPDATE current_timestamp(),
  `statusPesanan` enum('BARU','DIPROSES','DISERAHKAN','DIBATALKAN','SELESAI') NOT NULL DEFAULT 'BARU',
  `idKasir` int(11) NOT NULL,
  `idBarista` int(11) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Triggers `pesanan`
--
DELIMITER $$
CREATE TRIGGER `trg_pesanan_cek_peran_insert` BEFORE INSERT ON `pesanan` FOR EACH ROW BEGIN
    IF (SELECT peran FROM pengguna WHERE idPengguna = NEW.idKasir) <> 'KASIR' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'idKasir harus merujuk pada pengguna dengan peran KASIR';
    END IF;
    IF NEW.idBarista IS NOT NULL AND (SELECT peran FROM pengguna WHERE idPengguna = NEW.idBarista) <> 'BARISTA' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'idBarista harus merujuk pada pengguna dengan peran BARISTA';
    END IF;
END
$$
DELIMITER ;
DELIMITER $$
CREATE TRIGGER `trg_pesanan_cek_peran_update` BEFORE UPDATE ON `pesanan` FOR EACH ROW BEGIN
    IF (SELECT peran FROM pengguna WHERE idPengguna = NEW.idKasir) <> 'KASIR' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'idKasir harus merujuk pada pengguna dengan peran KASIR';
    END IF;
    IF NEW.idBarista IS NOT NULL AND (SELECT peran FROM pengguna WHERE idPengguna = NEW.idBarista) <> 'BARISTA' THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'idBarista harus merujuk pada pengguna dengan peran BARISTA';
    END IF;
END
$$
DELIMITER ;

-- --------------------------------------------------------

--
-- Table structure for table `produk`
--

CREATE TABLE `produk` (
  `idProduk` int(11) NOT NULL,
  `namaProduk` varchar(100) NOT NULL,
  `kategori` enum('MINUMAN','KUE') NOT NULL,
  `harga` double NOT NULL CHECK (`harga` >= 0),
  `aktif` tinyint(1) NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `produk`
--

INSERT INTO `produk` (`idProduk`, `namaProduk`, `kategori`, `harga`, `aktif`) VALUES
(1, 'Kopi Susu Roppa', 'MINUMAN', 22000, 1),
(2, 'Matcha Latte', 'MINUMAN', 25000, 1),
(3, 'Americano', 'MINUMAN', 18000, 1),
(4, 'Croissant Butter', 'KUE', 20000, 1),
(5, 'Cinnamon Roll', 'KUE', 23000, 1);

-- --------------------------------------------------------

--
-- Table structure for table `riwayat_status`
--

CREATE TABLE `riwayat_status` (
  `idRiwayat` int(11) NOT NULL,
  `idPesanan` int(11) NOT NULL,
  `idPengguna` int(11) NOT NULL,
  `statusLama` enum('BARU','DIPROSES','DISERAHKAN','DIBATALKAN','SELESAI') DEFAULT NULL,
  `statusBaru` enum('BARU','DIPROSES','DISERAHKAN','DIBATALKAN','SELESAI') NOT NULL,
  `waktuPerubahan` datetime NOT NULL DEFAULT current_timestamp(),
  `keterangan` varchar(255) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Indexes for dumped tables
--

--
-- Indexes for table `detail_pesanan`
--
ALTER TABLE `detail_pesanan`
  ADD PRIMARY KEY (`idDetail`),
  ADD KEY `idx_detail_pesanan` (`idPesanan`),
  ADD KEY `idx_detail_produk` (`idProduk`);

--
-- Indexes for table `pengguna`
--
ALTER TABLE `pengguna`
  ADD PRIMARY KEY (`idPengguna`),
  ADD UNIQUE KEY `username` (`username`);

--
-- Indexes for table `pesanan`
--
ALTER TABLE `pesanan`
  ADD PRIMARY KEY (`idPesanan`),
  ADD UNIQUE KEY `nomorPesanan` (`nomorPesanan`),
  ADD KEY `idx_pesanan_status_waktu` (`statusPesanan`,`waktuPemesanan`),
  ADD KEY `idx_pesanan_kasir` (`idKasir`),
  ADD KEY `idx_pesanan_barista` (`idBarista`);

--
-- Indexes for table `produk`
--
ALTER TABLE `produk`
  ADD PRIMARY KEY (`idProduk`);

--
-- Indexes for table `riwayat_status`
--
ALTER TABLE `riwayat_status`
  ADD PRIMARY KEY (`idRiwayat`),
  ADD KEY `idx_riwayat_pesanan_waktu` (`idPesanan`,`waktuPerubahan`),
  ADD KEY `idx_riwayat_pengguna` (`idPengguna`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `detail_pesanan`
--
ALTER TABLE `detail_pesanan`
  MODIFY `idDetail` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `pengguna`
--
ALTER TABLE `pengguna`
  MODIFY `idPengguna` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=4;

--
-- AUTO_INCREMENT for table `pesanan`
--
ALTER TABLE `pesanan`
  MODIFY `idPesanan` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `produk`
--
ALTER TABLE `produk`
  MODIFY `idProduk` int(11) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=6;

--
-- AUTO_INCREMENT for table `riwayat_status`
--
ALTER TABLE `riwayat_status`
  MODIFY `idRiwayat` int(11) NOT NULL AUTO_INCREMENT;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `detail_pesanan`
--
ALTER TABLE `detail_pesanan`
  ADD CONSTRAINT `fk_detail_pesanan` FOREIGN KEY (`idPesanan`) REFERENCES `pesanan` (`idPesanan`) ON DELETE CASCADE ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_detail_produk` FOREIGN KEY (`idProduk`) REFERENCES `produk` (`idProduk`) ON UPDATE CASCADE;

--
-- Constraints for table `pesanan`
--
ALTER TABLE `pesanan`
  ADD CONSTRAINT `fk_pesanan_barista` FOREIGN KEY (`idBarista`) REFERENCES `pengguna` (`idPengguna`) ON DELETE SET NULL ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_pesanan_kasir` FOREIGN KEY (`idKasir`) REFERENCES `pengguna` (`idPengguna`) ON UPDATE CASCADE;

--
-- Constraints for table `riwayat_status`
--
ALTER TABLE `riwayat_status`
  ADD CONSTRAINT `fk_riwayat_pengguna` FOREIGN KEY (`idPengguna`) REFERENCES `pengguna` (`idPengguna`) ON UPDATE CASCADE,
  ADD CONSTRAINT `fk_riwayat_pesanan` FOREIGN KEY (`idPesanan`) REFERENCES `pesanan` (`idPesanan`) ON DELETE CASCADE ON UPDATE CASCADE;
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
