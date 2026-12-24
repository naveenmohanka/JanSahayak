
from types import SimpleNamespace
from unittest.mock import Mock, call

import pytest
from google.genai import errors

from app.services.mitra_service import (
    MitraUnavailableError,
    generate_with_retry,
)


@pytest.fixture(autouse=True)
def configured_test_model(monkeypatch):
    monkeypatch.setenv("MITRA_MODEL", "test-model")


def make_api_error(status_code):
    return errors.APIError(
        code=status_code,
        response_json={"error": {"message": "Temporary test error"}},
    )


def test_retries_after_503_then_succeeds(monkeypatch):
    client = Mock()
    response = SimpleNamespace(text="Hello from Mitra")

    client.models.generate_content.side_effect = [
        make_api_error(503),
        response,
    ]

    sleep_mock = Mock()
    monkeypatch.setattr(
        "app.services.mitra_service.time.sleep",
        sleep_mock,
    )

    result = generate_with_retry(client, {"message": "Hello"})

    assert result.text == "Hello from Mitra"
    assert client.models.generate_content.call_count == 2
    sleep_mock.assert_called_once_with(1)


def test_retries_after_429_then_succeeds(monkeypatch):
    client = Mock()
    response = SimpleNamespace(text="Success")

    client.models.generate_content.side_effect = [
        make_api_error(429),
        response,
    ]

    sleep_mock = Mock()
    monkeypatch.setattr(
        "app.services.mitra_service.time.sleep",
        sleep_mock,
    )

    result = generate_with_retry(client, {"message": "Hello"})

    assert result.text == "Success"
    assert client.models.generate_content.call_count == 2
    sleep_mock.assert_called_once_with(1)


def test_raises_unavailable_after_four_failed_attempts(monkeypatch):
    client = Mock()
    client.models.generate_content.side_effect = [
        make_api_error(503),
        make_api_error(503),
        make_api_error(503),
        make_api_error(503),
    ]

    sleep_mock = Mock()
    monkeypatch.setattr(
        "app.services.mitra_service.time.sleep",
        sleep_mock,
    )

    with pytest.raises(MitraUnavailableError):
        generate_with_retry(client, {"message": "Hello"})

    assert client.models.generate_content.call_count == 4
    assert sleep_mock.call_args_list == [
        call(1),
        call(2),
        call(4),
    ]


def test_does_not_retry_non_retryable_error(monkeypatch):
    client = Mock()
    error = make_api_error(400)

    client.models.generate_content.side_effect = error

    sleep_mock = Mock()
    monkeypatch.setattr(
        "app.services.mitra_service.time.sleep",
        sleep_mock,
    )

    with pytest.raises(errors.APIError):
        generate_with_retry(client, {"message": "Hello"})

    assert client.models.generate_content.call_count == 1
    sleep_mock.assert_not_called()

def test_missing_mitra_model_fails_before_provider_call(monkeypatch):
    client = Mock()
    monkeypatch.delenv("MITRA_MODEL", raising=False)
    with pytest.raises(MitraUnavailableError, match="Mitra model is not configured"):
        generate_with_retry(client, {"message": "Hello"})
    client.models.generate_content.assert_not_called()


def test_blank_mitra_model_fails_before_provider_call(monkeypatch):
    client = Mock()
    monkeypatch.setenv("MITRA_MODEL", "  ")
    with pytest.raises(MitraUnavailableError, match="Mitra model is not configured"):
        generate_with_retry(client, {"message": "Hello"})
    client.models.generate_content.assert_not_called()


def test_model_configuration_is_stripped_and_forwarded(monkeypatch):
    client = Mock()
    client.models.generate_content.return_value = Mock(text="Reply")
    monkeypatch.setenv("MITRA_MODEL", "  test-model  ")
    generate_with_retry(client, {"message": "Hello"})
    assert client.models.generate_content.call_args.kwargs["model"] == "test-model"
