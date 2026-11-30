
const express = require("express");
const cors = require("cors");
require("dotenv").config();

const { connectDB } = require("./config/db");

const authRoutes = require("./routes/authRoutes");
const userRoutes = require("./routes/userRoutes");
const messageRoutes = require("./routes/messageRoutes");
const conversationRoutes = require("./routes/conversationRoutes");

const app = express();

// Middleware
app.use(express.json());
app.use(cors());

// Kiem tra request tu Postman
app.use((req, res, next) => {
    console.log("========== REQUEST ==========");
    console.log("METHOD:", req.method);
    console.log("URL:", req.originalUrl);
    next();
});

// API kiem tra server
app.get("/", (req, res) => {
    res.json({
        success: true,
        message: "Backend Chat Online dang hoat dong!"
    });
});

// API test
app.post("/api/test", (req, res) => {
    console.log("API TEST DA DUOC GOI!");

    res.json({
        success: true,
        message: "API TEST HOAT DONG!"
    });
});

// API dang ky, dang nhap
app.use("/api/auth", authRoutes);

// API danh sach nguoi dung
app.use("/api/users", userRoutes);

// API gui va nhan tin nhan
app.use("/api/messages", messageRoutes);

// API tim va tao cuoc tro chuyen
app.use("/api/conversations", conversationRoutes);

// KIEM TRA CAC ROUTE CONVERSATION
console.log(
    "CONVERSATION ROUTES:",
    conversationRoutes.stack
        .filter(layer => layer.route)
        .map(layer => ({
            path: layer.route.path,
            methods: layer.route.methods
        }))
);

// Xu ly API khong ton tai
app.use((req, res) => {
    res.status(404).json({
        success: false,
        message: "Khong tim thay API!",
        path: req.originalUrl
    });
});

// Khoi dong server
const PORT = process.env.PORT || 3000;

async function startServer() {
    try {
        await connectDB();

        app.listen(PORT, "0.0.0.0", () => {
            console.log("Backend Chat Online dang chay!");
            console.log(`Server: http://localhost:${PORT}`);
        });

    } catch (error) {
        console.error("Khong the khoi dong Backend!", error);
        process.exit(1);
    }
}

startServer();
