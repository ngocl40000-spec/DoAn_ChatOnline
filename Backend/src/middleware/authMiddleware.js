
const jwt = require("jsonwebtoken");

function verifyToken(req, res, next) {
    try {
        const authHeader = req.headers.authorization;

        // DEBUG: Kiem tra Authorization
        console.log("========== AUTH DEBUG ==========");
        console.log(
            "AUTH HEADER:",
            authHeader ? "Da nhan Authorization" : "Khong co Authorization"
        );

        // Kiem tra Bearer Token
        if (!authHeader || !authHeader.startsWith("Bearer ")) {
            console.log("LOI: Khong co Bearer Token");

            return res.status(401).json({
                success: false,
                message: "Vui long dang nhap!"
            });
        }

        const token = authHeader.split(" ")[1];

        // Giai ma JWT
        const decoded = jwt.verify(
            token,
            process.env.JWT_SECRET
        );

        // DEBUG: Hien thi thong tin JWT
        console.log("JWT DECODED:", {
            user_id: decoded.user_id,
            username: decoded.username
        });

        req.user = decoded;

        console.log("XAC THUC JWT THANH CONG");
        console.log("================================");

        next();

    } catch (error) {
        console.log("JWT ERROR:", error.message);

        return res.status(401).json({
            success: false,
            message: "Token khong hop le hoac da het han!"
        });
    }
}

module.exports = verifyToken;
