const express = require("express");

const app = express();

app.use(express.json({ limit: "1mb" }));

const PORT = process.env.PORT || 3000;

app.get("/", (req, res) => {
  res.json({
    status: "online",
    app: "LABEEB AI",
    message: "خادم لبيب يعمل بنجاح"
  });
});

app.post("/chat", async (req, res) => {
  try {
    const { message } = req.body;

    if (!message || typeof message !== "string" || !message.trim()) {
      return res.status(400).json({
        error: "الرجاء كتابة رسالة صحيحة"
      });
    }

    if (message.length > 10000) {
      return res.status(400).json({
        error: "الرسالة طويلة جداً"
      });
    }

    if (!process.env.OPENAI_API_KEY) {
      return res.status(500).json({
        error: "مفتاح الذكاء الاصطناعي غير مضبوط"
      });
    }

    const response = await fetch(
      "https://api.openai.com/v1/responses",
      {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          "Authorization": `Bearer ${process.env.OPENAI_API_KEY}`
        },
        body: JSON.stringify({
          model: process.env.OPENAI_MODEL || "gpt-6.2-sol",
          instructions: "أنت لبيب، مساعد ذكاء اصطناعي عربي ذكي. أجب بوضوح ودقة، وتحدث بلغة المستخدم.",
          input: message
        })
      }
    );

    const data = await response.json();

    if (!response.ok) {
      console.error(data);
      return res.status(response.status).json({
        error: "حدث خطأ أثناء الاتصال بمحرك الذكاء الاصطناعي"
      });
    }

    const answer = (data.output || [])
      .filter(item => item.type === "message")
      .flatMap(item => item.content || [])
      .filter(item => item.type === "output_text")
      .map(item => item.text)
      .join("\n");

    res.json({
      success: true,
      reply: answer
    });

  } catch (error) {
    console.error(error);

    res.status(500).json({
      error: "حدث خطأ داخلي في خادم لبيب"
    });
  }
});

app.listen(PORT, "0.0.0.0", () => {
  console.log(`LABEEB server running on port ${PORT}`);
});
