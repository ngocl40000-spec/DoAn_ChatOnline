
const { connectDB, db } = require("./src/config/db");

async function testConnection() {
    try {
        await connectDB();

        const [rows] = await db.query(
            "SELECT DATABASE() AS db_name"
        );

        console.log("Database dang su dung:", rows[0].db_name);

    } catch (error) {
        console.log("Khong the ket noi MySQL!");
        console.log(error.message);
    } finally {
        await db.end();
    }
}

testConnection();
