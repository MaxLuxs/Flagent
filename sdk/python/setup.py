from setuptools import setup, find_packages

with open("README.md", "r", encoding="utf-8") as fh:
    long_description = fh.read()

setup(
    name="flagent-python-client",
    version="0.7.0",
    author="Flagent Team",
    author_email="support@flagent.io",
    description="Python client for Flagent feature flags and experimentation platform",
    long_description=long_description,
    long_description_content_type="text/markdown",
    url="https://github.com/MaxLuxs/Flagent",
    packages=find_packages(where="src", exclude=["flagent._generated.test", "flagent._generated.test.*"]),
    package_dir={"": "src"},
    classifiers=[
        "Development Status :: 4 - Beta",
        "Intended Audience :: Developers",
        "License :: OSI Approved :: Apache Software License",
        "Programming Language :: Python :: 3",
        "Programming Language :: Python :: 3.11",
        "Programming Language :: Python :: 3.12",
        "Programming Language :: Python :: 3.13",
        "Topic :: Software Development :: Libraries",
    ],
    python_requires=">=3.11",
    install_requires=[
        "aiohttp>=3.14.5",
        "aiohttp-retry>=2.9.1",
        "python-dateutil>=4.0.0",
        "pydantic>=2.14.4",
        "typing-extensions>=4.16.0",
    ],
    extras_require={
        "dev": [
            "pytest>=9.2.0",
            "pytest-asyncio>=1.5.0",
            "pytest-cov>=7.1.0",
            "black>=26.12.0",
            "isort>=9.0.2",
            "mypy>=2.5.0",
            "flake8>=7.5.0",
        ],
    },
)
