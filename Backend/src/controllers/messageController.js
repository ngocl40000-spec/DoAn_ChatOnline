
const { db } = require("../config/db");

// ==========================================
// GỬI TIN NHẮN
// ==========================================
const sendMessage = async (req, res) => {
    try {
        const senderId = req.user.user_id;

        const {
            conversation_id,
            content,
            message_type = "text"
        } = req.body;

        // Kiểm tra dữ liệu đầu vào
        if (
            !conversation_id ||
            !Number.isInteger(Number(conversation_id)) ||
            Number(conversation_id) <= 0
        ) {
            return res.status(400).json({
                success: false,
                message: "Conversation ID không hợp lệ!"
            });
        }

        if (!content || typeof content !== "string" || !content.trim()) {
            return res.status(400).json({
                success: false,
                message: "Nội dung tin nhắn không được để trống!"
            });
        }

        const validTypes = ["text", "image", "video", "file"];

        if (!validTypes.includes(message_type)) {
            return res.status(400).json({
                success: false,
                message: "Loại tin nhắn không hợp lệ!"
            });
        }

        // Kiểm tra người gửi có thuộc cuộc trò chuyện không
        const [members] = await db.query(
            `SELECT *
             FROM conversation_members
             WHERE conversation_id = ?
             AND user_id = ?`,
            [conversation_id, senderId]
        );

        if (members.length === 0) {
            return res.status(403).json({
                success: false,
                message: "Bạn không thuộc cuộc trò chuyện này!"
            });
        }

        // Lưu tin nhắn vào database
        const [result] = await db.query(
            `INSERT INTO messages
             (conversation_id, sender_id, content, message_type)
             VALUES (?, ?, ?, ?)`,
            [
                conversation_id,
                senderId,
                content.trim(),
                message_type
            ]
        );

        // Lấy tên người gửi
        const [users] = await db.query(
            `SELECT
                user_id,
                username,
                full_name
             FROM users
             WHERE user_id = ?`,
            [senderId]
        );

        const senderName = users.length > 0
            ? (users[0].full_name || users[0].username)
            : "Thành viên";

        return res.status(201).json({
            success: true,
            message: "Gửi tin nhắn thành công!",
            data: {
                message_id: result.insertId,
                conversation_id: Number(conversation_id),
                sender_id: senderId,
                sender_name: senderName,
                content: content.trim(),
                message_type: message_type
            }
        });

    } catch (error) {
        console.error("Lỗi gửi tin nhắn:", error);

        return res.status(500).json({
            success: false,
            message: "Lỗi máy chủ khi gửi tin nhắn!",
            error: error.message
        });
    }
};


// ==========================================
// LẤY DANH SÁCH TIN NHẮN
// ==========================================
const getMessages = async (req, res) => {
    try {
        const currentUserId = req.user.user_id;

        const conversationId = Number(req.params.conversation_id);

        // Kiểm tra conversation ID
        if (
            !Number.isInteger(conversationId) ||
            conversationId <= 0
        ) {
            return res.status(400).json({
                success: false,
                message: "Conversation ID không hợp lệ!"
            });
        }

        // Kiểm tra người dùng có thuộc cuộc trò chuyện không
        const [members] = await db.query(
            `SELECT *
             FROM conversation_members
             WHERE conversation_id = ?
             AND user_id = ?`,
            [conversationId, currentUserId]
        );

        if (members.length === 0) {
            return res.status(403).json({
                success: false,
                message: "Bạn không có quyền xem cuộc trò chuyện này!"
            });
        }

        // Lấy tin nhắn kèm tên người gửi
        const [messages] = await db.query(
            `SELECT
                m.message_id,
                m.conversation_id,
                m.sender_id,
                COALESCE(
                    NULLIF(u.full_name, ''),
                    u.username,
                    'Thành viên'
                ) AS sender_name,
                m.content,
                m.message_type,
                m.sent_at,
                m.is_read
             FROM messages m
             LEFT JOIN users u
                ON m.sender_id = u.user_id
             WHERE m.conversation_id = ?
             ORDER BY m.sent_at ASC, m.message_id ASC`,
            [conversationId]
        );

        return res.status(200).json({
            success: true,
            message: "Lấy tin nhắn thành công!",
            data: messages
        });

    } catch (error) {
        console.error("Lỗi lấy tin nhắn:", error);

        return res.status(500).json({
            success: false,
            message: "Lỗi máy chủ khi lấy tin nhắn!",
            error: error.message
        });
    }
};


module.exports = {
    sendMessage,
    getMessages
};
