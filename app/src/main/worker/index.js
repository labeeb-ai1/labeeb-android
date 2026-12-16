export default {
  async fetch(request, env) {
    const headers = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    };

    const reply = (data, status = 200) =>
      new Response(JSON.stringify(data), {
        status,
        headers: {
          ...headers,
          "Content-Type": "application/json; charset=UTF-8"
        }
      });

    if (request.method === "OPTIONS") {
      return new Response(null, { headers });
    }

    if (request.method === "GET") {
      return reply({
        app: "LABEEB",
        status: "online"
      });
    }

    if (request.method !== "POST") {
      return reply({ error: "Method not allowed" }, 405);
    }

    if (!env.OPENAI_API_KEY) {
      return reply({ error: "API key missing" }, 500);
    }

    try {
      const body = await request.json();

      if (
        typeof body.message !== "string" ||
        !body.message.trim()
      ) {
        return reply({ error: "Message is required" }, 400);
      }

      if (body.message.length > 12000) {
        return reply({ error: "Message too long" }, 413);
      }

      const response = await fetch(
        "https://api.openai.com/v1/responses",
        {
          method: "POST",
          headers: {
            "Authorization": `Bearer ${env.OPENAI_API_KEY}`,
            "Content-Type": "application/json"
          },
          body: JSON.stringify({
            model: "gpt-6-luna",
            instructions:
              "أنت لبيب، مساعد ذكاء اصطناعي عربي. أجب بدقة ووضوح، وساعد المستخدم في البرمجة والكتابة والترجمة والشرح وحل المشكلات.",
            input: body.message,
            max_output_tokens: 700
          })
        }
      );

      if (!response.ok) {
        return reply({
          error: "AI service error",
          status: response.status
        }, 502);
      }

      const result = await response.json();

      const answer = (result.output || [])
        .filter(item => item.type === "message")
        .flatMap(item => item.content || [])
        .filter(item => item.type === "output_text")
        .map(item => item.text)
        .join("\n");

      if (!answer) {
        return reply({ error: "Empty response" }, 502);
      }

      return reply({ reply: answer });

    } catch (error) {
      return reply({ error: "Request failed" }, 500);
    }
  }
};
  

