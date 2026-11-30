const express = require("express");
const router = express.Router();

const { getUsers } = require("../controllers/userController");
const verifyToken = require("../middleware/authMiddleware");

console.log("USER ROUTES DA DUOC NAP!");

router.get("/", verifyToken, getUsers);

module.exports = router;