
const { db } = require("../config/db");

// Lấy danh sách người dùng
async function getUsers(req, res) {
    try {
        const currentUserId = req.user.user_id;

        const [users] = await db.query(
            `SELECT
                user_id,
                username,
                full_name,
                email,
                avatar,
                status
             FROM users
             WHERE user_id != ?
             ORDER BY full_name ASC`,
            [currentUserId]
        );

        return res.status(200).json({
            success: true,
            message: "Lay danh sach nguoi dung thanh cong!",
            users: users
        });

    } catch (error) {
        console.error("Loi lay danh sach nguoi dung:", error);

        return res.status(500).json({
            success: false,
            message: "Loi may chu!"
        });
    }
}

module.exports = { getUsers };
