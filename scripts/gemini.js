const { GoogleGenerativeAI } = require("@google/generative-ai");

async function run() {
  const apiKey = process.env.GEMINI_API_KEY;
  const genAI = new GoogleGenerativeAI(apiKey);
  
  try {
    // 1.5-flash 대신 가장 기본형인 gemini-2.5-flash 시도
    const model = genAI.getGenerativeModel({ model: "gemini-2.5-flash" });

    const result = await model.generateContent("연결 확인");
    console.log("✅ 드디어 성공했습니다!");
    console.log(result.response.text());
  } catch (err) {
    console.log("❌ 여전히 에러가 납니다. 아래 메시지를 확인하세요:");
    console.error(err.message);
  }
}
run();
