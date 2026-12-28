//! Calls to the TX Monitor API.

use std::time::Duration;

use reqwest::{Client, Method, Response, StatusCode, redirect::Policy};
use serde::Serialize;
use serde_json::Value;

const ANSWER_TIMEOUT: Duration = Duration::from_secs(15);
const CONNECT_TIMEOUT: Duration = Duration::from_secs(4);

/// What the page is told when a call fails. Status 0 means that there was no answer.
#[derive(Debug, Serialize)]
pub struct ApiError {
    pub status: u16,
    pub message: String,
}

impl ApiError {
    pub fn new(status: u16, message: impl Into<String>) -> Self {
        Self { status, message: message.into() }
    }

    fn unreachable() -> Self {
        Self::new(0, "TX Monitor's server does not answer. Check that the API is running.")
    }
}

pub struct ApiClient(Client);

impl ApiClient {
    pub fn new() -> reqwest::Result<Self> {
        // Redirects could carry the token to another address.
        Client::builder()
            .connect_timeout(CONNECT_TIMEOUT)
            .redirect(Policy::none())
            .no_proxy()
            .build()
            .map(Self)
    }

    pub async fn call(
        &self,
        server: &str,
        token: Option<&str>,
        method: &str,
        path: &str,
        body: Option<Value>,
    ) -> Result<Value, ApiError> {
        let method = match method {
            "GET" => Method::GET,
            "POST" => Method::POST,
            "PATCH" => Method::PATCH,
            "DELETE" => Method::DELETE,
            _ => return Err(ApiError::new(400, "This method is not supported")),
        };
        let mut request = self
            .0
            .request(method, address(server, path)?)
            .timeout(ANSWER_TIMEOUT);
        if let Some(token) = token {
            request = request.bearer_auth(token);
        }
        if let Some(body) = body {
            request = request.json(&body);
        }
        let answer = request.send().await.map_err(|_| ApiError::unreachable())?;
        read(answer).await
    }

    pub async fn stream(&self, server: &str, token: &str) -> Result<Response, ApiError> {
        let answer = self
            .0
            .get(address(server, "/stream")?)
            .bearer_auth(token)
            .send()
            .await
            .map_err(|_| ApiError::unreachable())?;
        if answer.status().is_success() { Ok(answer) } else { Err(failure(answer).await) }
    }
}

fn address(server: &str, path: &str) -> Result<String, ApiError> {
    let route = path.split('?').next().unwrap_or_default();
    let safe = route.starts_with('/')
        && !route.contains("//")
        && route.bytes().all(|b| b.is_ascii_alphanumeric() || matches!(b, b'/' | b'-'));
    if safe {
        Ok(format!("{server}/api/v1{path}"))
    } else {
        Err(ApiError::new(400, "This address is not allowed"))
    }
}

async fn read(answer: Response) -> Result<Value, ApiError> {
    if !answer.status().is_success() {
        return Err(failure(answer).await);
    }
    let unreadable = || ApiError::new(0, "The server sent an answer we cannot read");
    let body = answer.bytes().await.map_err(|_| unreadable())?;
    if body.is_empty() {
        return Ok(Value::Null);
    }
    serde_json::from_slice(&body).map_err(|_| unreadable())
}

async fn failure(answer: Response) -> ApiError {
    let status = answer.status();
    let detail = answer
        .json::<Value>()
        .await
        .ok()
        .and_then(|body| body.get("detail").and_then(Value::as_str).map(str::to_string));
    let message = detail.unwrap_or_else(|| match status {
        StatusCode::UNAUTHORIZED => "Please sign in again".to_string(),
        _ => format!("The server answered with status {status}"),
    });
    ApiError::new(status.as_u16(), message)
}

#[cfg(test)]
mod tests {
    use serde_json::{Value, json};
    use tauri::{async_runtime::block_on, http};

    use super::{address, read};

    fn answer(status: u16, body: &'static str) -> reqwest::Response {
        http::Response::builder().status(status).body(body).unwrap().into()
    }

    #[test]
    fn reads_answers_with_and_without_content() {
        assert_eq!(block_on(read(answer(201, ""))).unwrap(), Value::Null);
        assert_eq!(block_on(read(answer(204, ""))).unwrap(), Value::Null);
        assert_eq!(block_on(read(answer(200, "[1]"))).unwrap(), json!([1]));
        assert!(block_on(read(answer(200, "<html>"))).is_err());
        assert!(block_on(read(answer(404, ""))).is_err());
    }

    #[test]
    fn only_reaches_the_api() {
        assert_eq!(address("http://x", "/issues?q=a%2Fb").unwrap(), "http://x/api/v1/issues?q=a%2Fb");
        for bad in ["", "issues", "/../health", "//evil", "/issues/%2e%2e/x", "@evil/x", "/a#b"] {
            assert!(address("http://x", bad).is_err(), "{bad}");
        }
    }
}
