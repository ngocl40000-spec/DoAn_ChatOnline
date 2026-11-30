
const express = require("express");
const router = express.Router();

const {
    createOrGetConversation,
    createGroupConversation,
    getConversations,
    getGroupMembers,
    addGroupMember,
    removeGroupMember,
    leaveGroup
} = require("../controllers/conversationController");

const verifyToken = require("../middleware/authMiddleware");

// Tao hoac mo cuoc tro chuyen rieng
router.post("/", verifyToken, createOrGetConversation);

// Tao nhom chat
router.post("/group", verifyToken, createGroupConversation);

// Lay danh sach cuoc tro chuyen
router.get("/", verifyToken, getConversations);

// Xem danh sach thanh vien nhom
router.get("/:conversation_id/members", verifyToken, getGroupMembers);

// Them thanh vien vao nhom
router.post("/:conversation_id/members", verifyToken, addGroupMember);

// Xoa thanh vien khoi nhom
router.delete(
    "/:conversation_id/members/:user_id",
    verifyToken,
    removeGroupMember
);

// Tu roi nhom
router.post("/:conversation_id/leave", verifyToken, leaveGroup);

module.exports = router;
