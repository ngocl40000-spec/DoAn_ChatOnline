
const mysql = require("mysql2/promise");
require("dotenv").config();

// Cấu hình kết nối MySQL
const db = mysql.createPool({
    host: process.env.DB_HOST,
    user: process.env.DB_USER,
    password: process.env.DB_PASSWORD,
    database: process.env.DB_NAME,
    port: Number(process.env.DB_PORT) || 3306,

    waitForConnections: true,
    connectionLimit: 10,
    queueLimit: 0
});

// Hàm kiểm tra kết nối
async function connectDB() {
    try {
        const connection = await db.getConnection();

        console.log("Ket noi MySQL thanh cong!");

        connection.release();
    } catch (error) {
        console.log("Ket noi MySQL that bai!");
        console.log(error.message);
        throw error;
    }
}

module.exports = { db, connectDB };
