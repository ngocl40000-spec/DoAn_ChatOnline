
const { db } = require("../config/db");
const bcrypt = require("bcryptjs");

// API đăng ký tài khoản
async function register(req, res) {
    try {
        const {
            username,
            password,
            full_name,
            email,
            phone
        } = req.body;

        // Kiểm tra dữ liệu bắt buộc
        if (!username || !password || !full_name) {
            return res.status(400).json({
                success: false,
                message: "Vui long nhap day du thong tin!"
            });
        }

        // Kiểm tra độ dài mật khẩu
        if (password.length < 6) {
            return res.status(400).json({
                success: false,
                message: "Mat khau phai co it nhat 6 ky tu!"
            });
        }

        // Kiểm tra username đã tồn tại
        const [existingUser] = await db.query(
            "SELECT user_id FROM users WHERE username = ?",
            [username]
        );

        if (existingUser.length > 0) {
            return res.status(409).json({
                success: false,
                message: "Ten dang nhap da ton tai!"
            });
        }

        // Mã hóa mật khẩu
        const hashedPassword = await bcrypt.hash(password, 10);

        // Thêm tài khoản vào database
        const [result] = await db.query(
            `INSERT INTO users
            (username, password, full_name, email, phone)
            VALUES (?, ?, ?, ?, ?)`,
            [
                username,
                hashedPassword,
                full_name,
                email || null,
                phone || null
            ]
        );

        return res.status(201).json({
            success: true,
            message: "Dang ky tai khoan thanh cong!",
            user_id: result.insertId
        });

    } catch (error) {
        console.error("Loi dang ky:", error);

        return res.status(500).json({
            success: false,
            message: "Loi may chu!"
        });
    }
}

// API DANG NHAP TAI KHOAN
async function login(req, res) {
    try {
        const { username, password } = req.body;

        // 1. Kiem tra du lieu dau vao
        if (
            typeof username !== "string" ||
            typeof password !== "string" ||
            !username.trim() ||
            !password
        ) {
            return res.status(400).json({
                success: false,
                message: "Vui long nhap ten dang nhap va mat khau!"
            });
        }

        // 2. Tim tai khoan trong MySQL
        const [users] = await db.query(
            `SELECT
                user_id,
                username,
                password,
                full_name,
                email,
                avatar,
                status
             FROM users
             WHERE username = ?
             LIMIT 1`,
            [username.trim()]
        );

        // 3. Kiem tra tai khoan
        if (users.length === 0) {
            return res.status(401).json({
                success: false,
                message: "Ten dang nhap hoac mat khau khong chinh xac!"
            });
        }

        const user = users[0];

        // 4. So sanh mat khau voi mat khau da ma hoa
        const isMatch = await bcrypt.compare(
            password,
            user.password
        );

        if (!isMatch) {
            return res.status(401).json({
                success: false,
                message: "Ten dang nhap hoac mat khau khong chinh xac!"
            });
        }

        // 5. Tao JWT Token
        const jwt = require("jsonwebtoken");

        const token = jwt.sign(
            {
                user_id: user.user_id,
                username: user.username
            },
            process.env.JWT_SECRET,
            {
                expiresIn: "7d"
            }
        );

        // 6. Tra ket qua dang nhap
        return res.status(200).json({
            success: true,
            message: "Dang nhap thanh cong!",
            token: token,
            user: {
                user_id: user.user_id,
                username: user.username,
                full_name: user.full_name,
                email: user.email,
                avatar: user.avatar,
                status: user.status
            }
        });

    } catch (error) {
        console.error("Loi dang nhap:", error);

        return res.status(500).json({
            success: false,
            message: "Loi may chu!"
        });
    }
}

module.exports = { register, login };