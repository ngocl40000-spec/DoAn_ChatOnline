
const { db } = require("../config/db");

// Kiem tra nguoi dung co phai thanh vien nhom hay khong
async function checkGroupMember(connection, conversationId, userId) {
    const [rows] = await connection.query(
        `SELECT cm.role, c.type
         FROM conversation_members cm
         JOIN conversations c
            ON cm.conversation_id = c.conversation_id
         WHERE cm.conversation_id = ? AND cm.user_id = ?`,
        [conversationId, userId]
    );

    if (rows.length === 0 || rows[0].type !== "group") {
        return null;
    }

    return rows[0];
}

// Kiem tra quyen admin
async function checkGroupAdmin(connection, conversationId, userId) {
    const member = await checkGroupMember(
        connection,
        conversationId,
        userId
    );

    return member && member.role === "admin";
}


// API tim hoac tao cuoc tro chuyen rieng
async function createOrGetConversation(req, res) {
    let connection;

    try {
        const currentUserId = Number(req.user.user_id);
        const otherUserId = Number(req.body.other_user_id);

        if (
            !Number.isInteger(currentUserId) ||
            !Number.isInteger(otherUserId) ||
            currentUserId <= 0 ||
            otherUserId <= 0 ||
            currentUserId === otherUserId
        ) {
            return res.status(400).json({
                success: false,
                message: "User ID khong hop le!"
            });
        }

        connection = await db.getConnection();
        await connection.beginTransaction();

        const [users] = await connection.query(
            `SELECT user_id
             FROM users
             WHERE user_id IN (?, ?)`,
            [currentUserId, otherUserId]
        );

        if (users.length !== 2) {
            await connection.rollback();

            return res.status(404).json({
                success: false,
                message: "Khong tim thay nguoi dung!"
            });
        }

        const [conversations] = await connection.query(
            `SELECT c.conversation_id
             FROM conversations c
             JOIN conversation_members cm
                ON c.conversation_id = cm.conversation_id
             WHERE c.type = 'private'
             GROUP BY c.conversation_id
             HAVING COUNT(*) = 2
                AND COUNT(DISTINCT cm.user_id) = 2
                AND SUM(cm.user_id IN (?, ?)) = 2
             LIMIT 1`,
            [currentUserId, otherUserId]
        );

        if (conversations.length > 0) {
            await connection.commit();

            return res.status(200).json({
                success: true,
                message: "Cuoc tro chuyen da ton tai!",
                conversation_id: conversations[0].conversation_id,
                is_new: false
            });
        }

        const [result] = await connection.query(
            `INSERT INTO conversations (type)
             VALUES ('private')`
        );

        const conversationId = result.insertId;

        await connection.query(
            `INSERT INTO conversation_members
             (conversation_id, user_id)
             VALUES (?, ?), (?, ?)`,
            [
                conversationId,
                currentUserId,
                conversationId,
                otherUserId
            ]
        );

        await connection.commit();

        return res.status(201).json({
            success: true,
            message: "Tao cuoc tro chuyen thanh cong!",
            conversation_id: conversationId,
            is_new: true
        });

    } catch (error) {
        if (connection) await connection.rollback();

        console.error("Loi tao cuoc tro chuyen:", error);

        return res.status(500).json({
            success: false,
            message: "Loi may chu!"
        });

    } finally {
        if (connection) connection.release();
    }
}


// API tao nhom chat
async function createGroupConversation(req, res) {
    let connection;

    try {
        const currentUserId = Number(req.user.user_id);
        const groupName = String(req.body.group_name || "").trim();
        const memberIds = req.body.member_ids;

        if (!Number.isInteger(currentUserId) || currentUserId <= 0) {
            return res.status(401).json({
                success: false,
                message: "Nguoi dung khong hop le!"
            });
        }

        if (!groupName) {
            return res.status(400).json({
                success: false,
                message: "Vui long nhap ten nhom!"
            });
        }

        if (groupName.length > 100) {
            return res.status(400).json({
                success: false,
                message: "Ten nhom khong duoc qua 100 ky tu!"
            });
        }

        if (!Array.isArray(memberIds)) {
            return res.status(400).json({
                success: false,
                message: "Danh sach thanh vien khong hop le!"
            });
        }

        const selectedIds = memberIds.map(Number);

        if (
            selectedIds.some(id => !Number.isInteger(id) || id <= 0)
        ) {
            return res.status(400).json({
                success: false,
                message: "Co User ID khong hop le!"
            });
        }

        const uniqueMemberIds = [...new Set(selectedIds)];

        if (
            uniqueMemberIds.length < 2 ||
            uniqueMemberIds.includes(currentUserId)
        ) {
            return res.status(400).json({
                success: false,
                message: "Nhom phai co it nhat 2 thanh vien duoc chon!"
            });
        }

        const allMemberIds = [currentUserId, ...uniqueMemberIds];

        connection = await db.getConnection();
        await connection.beginTransaction();

        const placeholders = allMemberIds.map(() => "?").join(",");

        const [users] = await connection.query(
            `SELECT user_id
             FROM users
             WHERE user_id IN (${placeholders})`,
            allMemberIds
        );

        if (users.length !== allMemberIds.length) {
            await connection.rollback();

            return res.status(404).json({
                success: false,
                message: "Mot hoac nhieu thanh vien khong ton tai!"
            });
        }

        const [result] = await connection.query(
            `INSERT INTO conversations (conversation_name, type)
             VALUES (?, 'group')`,
            [groupName]
        );

        const conversationId = result.insertId;

        const memberValues = allMemberIds
            .map(() => "(?, ?, ?)")
            .join(", ");

        const memberParams = [];

        allMemberIds.forEach((userId, index) => {
            memberParams.push(
                conversationId,
                userId,
                index === 0 ? "admin" : "member"
            );
        });

        await connection.query(
            `INSERT INTO conversation_members
             (conversation_id, user_id, role)
             VALUES ${memberValues}`,
            memberParams
        );

        await connection.commit();

        return res.status(201).json({
            success: true,
            message: "Tao nhom chat thanh cong!",
            conversation_id: conversationId,
            group_name: groupName,
            member_count: allMemberIds.length
        });

    } catch (error) {
        if (connection) await connection.rollback();

        console.error("Loi tao nhom chat:", error);

        return res.status(500).json({
            success: false,
            message: "Loi may chu!"
        });

    } finally {
        if (connection) connection.release();
    }
}


// API lay danh sach cuoc tro chuyen
async function getConversations(req, res) {
    try {
        const currentUserId = Number(req.user.user_id);

        const [conversations] = await db.query(
            `SELECT
                c.conversation_id,

                CASE
                    WHEN c.type = 'group' THEN NULL
                    ELSE (
                        SELECT u.user_id
                        FROM conversation_members cm2
                        JOIN users u ON cm2.user_id = u.user_id
                        WHERE cm2.conversation_id = c.conversation_id
                            AND cm2.user_id <> ?
                        LIMIT 1
                    )
                END AS other_user_id,

                CASE
                    WHEN c.type = 'group'
                        THEN COALESCE(NULLIF(c.conversation_name, ''), 'Nhom chat')
                    ELSE (
                        SELECT u.full_name
                        FROM conversation_members cm2
                        JOIN users u ON cm2.user_id = u.user_id
                        WHERE cm2.conversation_id = c.conversation_id
                            AND cm2.user_id <> ?
                        LIMIT 1
                    )
                END AS other_user_name,

                c.type AS conversation_type,
                c.conversation_name,

                (
                    SELECT COUNT(*)
                    FROM conversation_members count_cm
                    WHERE count_cm.conversation_id = c.conversation_id
                ) AS member_count,

                (
                    SELECT m.content
                    FROM messages m
                    WHERE m.conversation_id = c.conversation_id
                    ORDER BY m.sent_at DESC, m.message_id DESC
                    LIMIT 1
                ) AS last_message,

                (
                    SELECT m.sent_at
                    FROM messages m
                    WHERE m.conversation_id = c.conversation_id
                    ORDER BY m.sent_at DESC, m.message_id DESC
                    LIMIT 1
                ) AS last_message_time

            FROM conversations c

            JOIN conversation_members my_cm
                ON c.conversation_id = my_cm.conversation_id

            WHERE my_cm.user_id = ?

                AND (
                    (
                        c.type = 'private'
                        AND (
                            SELECT COUNT(*)
                            FROM conversation_members all_cm
                            WHERE all_cm.conversation_id = c.conversation_id
                        ) = 2
                    )
                    OR c.type = 'group'
                )

            ORDER BY
                COALESCE(last_message_time, c.created_at) DESC`,
            [currentUserId, currentUserId, currentUserId]
        );

        return res.status(200).json({
            success: true,
            conversations
        });

    } catch (error) {
        console.error("Loi lay danh sach cuoc tro chuyen:", error);

        return res.status(500).json({
            success: false,
            message: "Loi may chu!"
        });
    }
}


// API xem danh sach thanh vien nhom
async function getGroupMembers(req, res) {
    try {
        const currentUserId = Number(req.user.user_id);
        const conversationId = Number(req.params.conversation_id);

        if (!Number.isInteger(conversationId) || conversationId <= 0) {
            return res.status(400).json({
                success: false,
                message: "Conversation ID khong hop le!"
            });
        }

        const member = await checkGroupMember(
            db,
            conversationId,
            currentUserId
        );

        if (!member) {
            return res.status(403).json({
                success: false,
                message: "Ban khong phai thanh vien cua nhom!"
            });
        }

        const [members] = await db.query(
            `SELECT
                u.user_id,
                u.username,
                u.full_name,
                cm.role,
                cm.joined_at
             FROM conversation_members cm
             JOIN users u ON cm.user_id = u.user_id
             WHERE cm.conversation_id = ?
             ORDER BY
                CASE WHEN cm.role = 'admin' THEN 0 ELSE 1 END,
                cm.joined_at ASC`,
            [conversationId]
        );

        return res.status(200).json({
            success: true,
            conversation_id: conversationId,
            members
        });

    } catch (error) {
        console.error("Loi lay thanh vien nhom:", error);

        return res.status(500).json({
            success: false,
            message: "Loi may chu!"
        });
    }
}


// API them thanh vien vao nhom (chi admin)
async function addGroupMember(req, res) {
    let connection;

    try {
        const currentUserId = Number(req.user.user_id);
        const conversationId = Number(req.params.conversation_id);
        const newUserId = Number(req.body.user_id);

        if (
            !Number.isInteger(conversationId) ||
            conversationId <= 0 ||
            !Number.isInteger(newUserId) ||
            newUserId <= 0
        ) {
            return res.status(400).json({
                success: false,
                message: "Thong tin khong hop le!"
            });
        }

        connection = await db.getConnection();
        await connection.beginTransaction();

        const isAdmin = await checkGroupAdmin(
            connection,
            conversationId,
            currentUserId
        );

        if (!isAdmin) {
            await connection.rollback();

            return res.status(403).json({
                success: false,
                message: "Chi truong nhom moi duoc them thanh vien!"
            });
        }

        const [users] = await connection.query(
            "SELECT user_id FROM users WHERE user_id = ?",
            [newUserId]
        );

        if (users.length === 0) {
            await connection.rollback();

            return res.status(404).json({
                success: false,
                message: "Khong tim thay nguoi dung!"
            });
        }

        const [existing] = await connection.query(
            `SELECT user_id
             FROM conversation_members
             WHERE conversation_id = ? AND user_id = ?`,
            [conversationId, newUserId]
        );

        if (existing.length > 0) {
            await connection.rollback();

            return res.status(409).json({
                success: false,
                message: "Nguoi dung da la thanh vien cua nhom!"
            });
        }

        await connection.query(
            `INSERT INTO conversation_members
             (conversation_id, user_id, role)
             VALUES (?, ?, 'member')`,
            [conversationId, newUserId]
        );

        await connection.commit();

        return res.status(201).json({
            success: true,
            message: "Them thanh vien thanh cong!"
        });

    } catch (error) {
        if (connection) await connection.rollback();

        console.error("Loi them thanh vien:", error);

        return res.status(500).json({
            success: false,
            message: "Loi may chu!"
        });

    } finally {
        if (connection) connection.release();
    }
}


// API xoa thanh vien khoi nhom (chi admin)
async function removeGroupMember(req, res) {
    let connection;

    try {
        const currentUserId = Number(req.user.user_id);
        const conversationId = Number(req.params.conversation_id);
        const targetUserId = Number(req.params.user_id);

        if (
            !Number.isInteger(conversationId) ||
            conversationId <= 0 ||
            !Number.isInteger(targetUserId) ||
            targetUserId <= 0
        ) {
            return res.status(400).json({
                success: false,
                message: "Thong tin khong hop le!"
            });
        }

        connection = await db.getConnection();
        await connection.beginTransaction();

        const isAdmin = await checkGroupAdmin(
            connection,
            conversationId,
            currentUserId
        );

        if (!isAdmin) {
            await connection.rollback();

            return res.status(403).json({
                success: false,
                message: "Chi truong nhom moi duoc xoa thanh vien!"
            });
        }

        if (currentUserId === targetUserId) {
            await connection.rollback();

            return res.status(400).json({
                success: false,
                message: "Hay su dung chuc nang roi nhom de roi nhom!"
            });
        }

        const [target] = await connection.query(
            `SELECT role
             FROM conversation_members
             WHERE conversation_id = ? AND user_id = ?`,
            [conversationId, targetUserId]
        );

        if (target.length === 0) {
            await connection.rollback();

            return res.status(404).json({
                success: false,
                message: "Thanh vien khong ton tai trong nhom!"
            });
        }

        if (target[0].role === "admin") {
            await connection.rollback();

            return res.status(400).json({
                success: false,
                message: "Khong the xoa truong nhom bang chuc nang nay!"
            });
        }

        await connection.query(
            `DELETE FROM conversation_members
             WHERE conversation_id = ? AND user_id = ?`,
            [conversationId, targetUserId]
        );

        await connection.commit();

        return res.status(200).json({
            success: true,
            message: "Xoa thanh vien thanh cong!"
        });

    } catch (error) {
        if (connection) await connection.rollback();

        console.error("Loi xoa thanh vien:", error);

        return res.status(500).json({
            success: false,
            message: "Loi may chu!"
        });

    } finally {
        if (connection) connection.release();
    }
}


// API thanh vien tu roi nhom
async function leaveGroup(req, res) {
    let connection;

    try {
        const currentUserId = Number(req.user.user_id);
        const conversationId = Number(req.params.conversation_id);

        if (!Number.isInteger(conversationId) || conversationId <= 0) {
            return res.status(400).json({
                success: false,
                message: "Conversation ID khong hop le!"
            });
        }

        connection = await db.getConnection();
        await connection.beginTransaction();

        const member = await checkGroupMember(
            connection,
            conversationId,
            currentUserId
        );

        if (!member) {
            await connection.rollback();

            return res.status(404).json({
                success: false,
                message: "Ban khong phai thanh vien cua nhom!"
            });
        }

        if (member.role === "admin") {
            const [admins] = await connection.query(
                `SELECT user_id
                 FROM conversation_members
                 WHERE conversation_id = ?
                   AND role = 'admin'
                   AND user_id <> ?`,
                [conversationId, currentUserId]
            );

            if (admins.length === 0) {
                await connection.rollback();

                return res.status(400).json({
                    success: false,
                    message: "Ban la admin cuoi cung. Hay chuyen quyen admin cho thanh vien khac truoc khi roi nhom!"
                });
            }
        }

        await connection.query(
            `DELETE FROM conversation_members
             WHERE conversation_id = ? AND user_id = ?`,
            [conversationId, currentUserId]
        );

        await connection.commit();

        return res.status(200).json({
            success: true,
            message: "Ban da roi nhom thanh cong!"
        });

    } catch (error) {
        if (connection) await connection.rollback();

        console.error("Loi roi nhom:", error);

        return res.status(500).json({
            success: false,
            message: "Loi may chu!"
        });

    } finally {
        if (connection) connection.release();
    }
}


module.exports = {
    createOrGetConversation,
    createGroupConversation,
    getConversations,
    getGroupMembers,
    addGroupMember,
    removeGroupMember,
    leaveGroup
};
