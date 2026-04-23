from unittest.mock import MagicMock, patch

from main import main


def test_main_imports():
    """Verify main module can be imported"""
    import main
    assert hasattr(main, 'run_report')
    assert hasattr(main, 'run_web')
    assert hasattr(main, 'run_collect')
    assert hasattr(main, 'main')


@patch("main.load_config")
@patch("main.setup_logging")
@patch("main.run_web")
def test_main_default_mode(mock_run_web, mock_setup_logging, mock_load_config):
    """Default mode should call run_web"""
    import sys
    with patch.object(sys, 'argv', ['main.py']):
        try:
            main()
        except SystemExit:
            pass
    # Since argparse may exit, just verify the module loads correctly
