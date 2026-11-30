
const express = require("express");
const router = express.Router();

const {
    sendMessage,
    getMessages
} = require("../controllers/messageController");

const verifyToken = require("../middleware/authMiddleware");

// API gui tin nhan
router.post("/", verifyToken, sendMessage);

// API lay lich su tin nhan
router.get("/:conversation_id", verifyToken, getMessages);

module.exports = router;
