import utils.DataConnect;
import java.sql.*;
import java.util.Scanner;
public class BaiThucHanh {
    public static void main(String[] args) {


        Scanner scanner = new Scanner(System.in);

        System.out.print("Nhập mã tài khoản gửi: ");
        String sendID = scanner.nextLine();

        System.out.print("Nhập mã tài khoản nhận: ");
        String receiveID = scanner.nextLine();

        System.out.print("Nhập số tiền cần chuyển: ");
        double transfer = scanner.nextDouble();


        try (Connection con = DataConnect.getConnection()) {

            con.setAutoCommit(false);

            try {
                String checkSql = "SELECT Balance FROM Accounts WHERE AccountId = ?";
                try (PreparedStatement pstmtCheck = con.prepareStatement(checkSql)) {
                    pstmtCheck.setString(1, sendID);
                    ResultSet rs = pstmtCheck.executeQuery();

                    if (rs.next()) {
                        double currentBalance = rs.getDouble("Balance");
                        if (currentBalance < transfer) {
                            System.out.println("Số dư tài khoản gửi không đủ");
                            con.rollback();
                            return;
                        }
                    } else {
                        System.out.println(" Không tìm thấy tài khoản gửi");
                        con.rollback();
                        return;
                    }
                }

                String callSql = "{call sp_UpdateBalance(?, ?)}";
                try (CallableStatement cstmt = con.prepareCall(callSql)) {
                    cstmt.setString(1, sendID);
                    cstmt.setDouble(2, -transfer);
                    cstmt.executeUpdate();

                    cstmt.setString(1, receiveID);
                    cstmt.setDouble(2, transfer);
                    cstmt.executeUpdate();
                }

                con.commit();
                System.out.println(" Giao dịch thành công");

                System.out.println("\n=== BIẾN ĐỘNG SỐ DƯ SAU GIAO DỊCH ===");
                String resultSql = "SELECT * FROM Accounts WHERE AccountId IN (?, ?)";
                try (PreparedStatement pstmtResult = con.prepareStatement(resultSql)) {
                    pstmtResult.setString(1, sendID);
                    pstmtResult.setString(2, receiveID);
                    ResultSet rsResult = pstmtResult.executeQuery();

                    System.out.printf("%-10s %-20s %-10s\n", "Mã Tài Khoản", "Tên Khách Hàng", "Số Dư Mới");
                    while (rsResult.next()) {
                        System.out.printf("%-10s %-20s %-10f\n",
                                rsResult.getString("AccountId"),
                                rsResult.getString("FullName"),
                                rsResult.getDouble("Balance"));
                    }
                }

            } catch (SQLException e) {
                System.out.println("Lỗi nghiệp vụ hoặc hệ thống tiến hành hoàn tác giao dịch");
                con.rollback();
                e.printStackTrace();
            }

        } catch (SQLException e) {
            System.out.println(" Lỗi kết nối Cơ sở dữ liệu");
            e.printStackTrace();
        }
    }
}
