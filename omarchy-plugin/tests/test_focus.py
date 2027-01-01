import json
import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "lib"))

from pomo_link.main import Engine


class FocusCommandTest(unittest.TestCase):
    """{"cmd":"start","minutes":N} starts an explicit-length work block (boond)."""

    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.engine = Engine(directory=self.tmp.name, stdout_status=False)

    def tearDown(self):
        self.engine.client.worker.stop()
        self.tmp.cleanup()

    def test_local_start_runs_requested_length(self):
        self.engine.client.set_mode("OFFLINE")
        reply = self.engine.handle_line('{"cmd":"start","minutes":10}')
        self.assertEqual(reply["status"], "running")
        self.assertEqual(reply["phase"], "work")
        self.assertEqual(reply["duration"], 600)
        self.assertGreaterEqual(reply["remaining"], 599)
        self.assertGreater(reply["start_time"], 0)

    def test_local_start_replaces_running_block(self):
        self.engine.client.set_mode("OFFLINE")
        self.engine.handle_line('{"cmd":"toggle"}')
        reply = self.engine.handle_line('{"cmd":"start","minutes":45}')
        self.assertEqual(reply["duration"], 45 * 60)

    def test_extend_with_seconds_adds_exactly(self):
        self.engine.client.set_mode("OFFLINE")
        self.engine.handle_line('{"cmd":"start","minutes":10}')
        reply = self.engine.handle_line('{"cmd":"extend","seconds":120}')
        self.assertEqual(reply["duration"], 720)

    def test_shrink_takes_time_off_the_same_block(self):
        self.engine.client.set_mode("OFFLINE")
        began = self.engine.handle_line('{"cmd":"start","minutes":25}')["start_time"]
        reply = self.engine.handle_line('{"cmd":"shrink","seconds":600}')
        self.assertEqual((reply["duration"], reply["start_time"], reply["status"]), (900, began, "running"))
        self.assertGreaterEqual(reply["remaining"], 899)
        for line in ('{"cmd":"shrink","seconds":900}', '{"cmd":"shrink"}', '{"cmd":"shrink","minutes":-5}'):
            self.engine.handle_line(line)
            self.assertEqual(self.engine.model.duration, 900, line)
        self.engine.handle_line('{"cmd":"toggle"}')
        self.engine.handle_line('{"cmd":"shrink","minutes":5}')
        self.assertEqual(self.engine.model.duration, 900, "a paused one stays as it is")

    def test_synced_shrink_posts_the_same_session(self):
        client = self.engine.client
        client.host, client.port, client.token = "phone", 9876, "token"
        self.engine.client.set_mode("OFFLINE")
        self.engine.handle_line('{"cmd":"start","minutes":25}')
        began = self.engine.model.start_time
        client.set_mode("SYNCED")
        posted = []
        client.post_command = lambda tag, path, body=None: posted.append((tag, path, body))
        self.engine._handle_ipc_line('{"cmd":"shrink","minutes":10}')
        self.engine.drain_pending_gesture()
        (tag, path, body), = posted
        self.assertEqual((tag, path), ("shrink", "/api/timer/adopt"))
        self.assertEqual((body["start_time"], body["phase"], body["status"], body["duration"]), (began, "work", "running", 900.0))
        self.assertTrue(890 < body["remaining"] <= 900)
        client.busy = False
        self.engine._handle_ipc_line('{"cmd":"shrink","minutes":30}')
        self.engine.drain_pending_gesture()
        self.assertEqual(len(posted), 1, "more than what is left is refused")
        self.assertFalse(client.busy)

    def test_a_command_lost_with_the_phone_runs_here_with_its_length(self):
        client = self.engine.client
        client.host, client.port, client.token = "phone", 9876, "token"
        client.ever_synced = True
        client.set_mode("SYNCED")
        client.post_command = lambda tag, path, body=None: None
        self.engine._handle_ipc_line('{"cmd":"start","minutes":25}')
        self.engine.drain_pending_gesture()
        client.mode = "CONNECTING"
        client.apply_result("start", (0, ""))
        self.assertEqual(client.replay_gesture, "start:1500")
        self.engine._queue_replay_gesture()
        self.assertEqual(len(self.engine.pending_ipc_at), len(self.engine.pending_ipc_gestures))
        self.engine.drain_pending_gesture()
        self.assertEqual((self.engine.model.status, self.engine.model.duration), ("running", 1500))

    def test_plain_extend_keeps_default(self):
        self.engine.client.set_mode("OFFLINE")
        self.engine.handle_line('{"cmd":"start","minutes":10}')
        reply = self.engine.handle_line('{"cmd":"extend"}')
        self.assertEqual(reply["duration"], 900)

    def test_invalid_duration_rejected(self):
        self.engine.client.set_mode("OFFLINE")
        for line in ('{"cmd":"start"}', '{"cmd":"start","minutes":-5}', '{"cmd":"start","minutes":"x"}',
                     '{"cmd":"start","minutes":100000}'):
            reply = self.engine.handle_line(line)
            self.assertEqual(reply.get("type"), "error", line)
        self.assertEqual(self.engine.model.status, "stopped")

    def test_synced_start_posts_adopt_with_length(self):
        client = self.engine.client
        client.host, client.port, client.token = "phone", 9876, "token"
        client.set_mode("SYNCED")
        posted = []
        client.post_command = lambda tag, path, body=None: posted.append((tag, path, body))
        self.engine._handle_ipc_line('{"cmd":"start","minutes":25}')
        self.engine.drain_pending_gesture()
        self.assertEqual(len(posted), 1)
        tag, path, body = posted[0]
        self.assertEqual((tag, path), ("start", "/api/timer/adopt"))
        self.assertEqual(body["status"], "running")
        self.assertEqual(body["phase"], "work")
        self.assertEqual(body["duration"], 1500.0)
        self.assertEqual(body["remaining"], 1500.0)
        self.assertGreater(body["start_time"], 0)

    def test_synced_start_conflict_shows_phone_clock(self):
        client = self.engine.client
        client.host, client.port, client.token = "phone", 9876, "token"
        client.set_mode("SYNCED")
        state = {"status": "running", "phase": "work", "remaining": 300, "duration": 1500,
                 "start_time": 1700000000, "completed": 2}
        applied = []
        client.apply_phone_object = lambda obj, force=False: applied.append(obj)
        client.apply_result("start", (409, json.dumps({"success": False, "error": "timer_busy", "state": state})))
        self.assertEqual(applied, [state])
        self.assertFalse(client.busy)


if __name__ == "__main__":
    unittest.main()
